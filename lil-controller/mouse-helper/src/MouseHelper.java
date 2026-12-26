import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;

import java.io.BufferedReader;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Ajudante do modo mouse: roda NO aparelho controlado (projetor/TV), via
 * app_process, e recebe comandos simples por linha do Lil Controller:
 *   S largura altura   tamanho da tela (só pro modo reserva)
 *   M dx dy            mover o cursor
 *   W roda             rolar (positivo = pra cima)
 *   D / U              apertar / soltar o clique esquerdo
 *   R                  clique direito
 *   C                  voltar o cursor pro meio da tela (modo reserva)
 *
 * Primeiro tenta criar um mouse virtual de verdade pelo /dev/uhid — aí o
 * Android mostra o cursor na tela igual a um mouse USB. Se o aparelho
 * bloquear (SELinux, ex.: Izy Play), cai pro modo reserva: injeta eventos
 * de mouse pelo InputManager nas coordenadas guardadas aqui. Nesse modo o
 * clique/rolagem funcionam, mas o desenho do cursor pode não aparecer.
 * Avisa o app com "UHID-OK" ou "INJECT-OK" na primeira linha da saída.
 */
public class MouseHelper {
    // Descritor HID de mouse comum: 3 botões + X/Y/roda relativos.
    private static final byte[] HID_DESCRIPTOR = new byte[]{
            0x05, 0x01, 0x09, 0x02, (byte) 0xA1, 0x01, 0x09, 0x01, (byte) 0xA1, 0x00,
            0x05, 0x09, 0x19, 0x01, 0x29, 0x03, 0x15, 0x00, 0x25, 0x01, (byte) 0x95, 0x03,
            0x75, 0x01, (byte) 0x81, 0x02, (byte) 0x95, 0x01, 0x75, 0x05, (byte) 0x81, 0x03,
            0x05, 0x01, 0x09, 0x30, 0x09, 0x31, 0x09, 0x38, 0x15, (byte) 0x81, 0x25, 0x7F,
            0x75, 0x08, (byte) 0x95, 0x03, (byte) 0x81, 0x06, (byte) 0xC0, (byte) 0xC0
    };

    private String uhidPath = "/dev/uhid";
    private FileOutputStream uhid;      // != null = mouse virtual de verdade
    private Object inputManager;        // modo reserva
    private Method injectMethod;

    private int buttons = 0;            // bit0 esquerdo, bit1 direito, bit2 meio
    private int screenW = 1920, screenH = 1080;
    private float x = 960f, y = 540f;  // posição guardada (modo reserva)
    private long downTime = 0;

    public static void main(String[] args) {
        MouseHelper helper = new MouseHelper();
        // Só pra teste fora do aparelho: caminho alternativo do uhid.
        if (args.length > 0) helper.uhidPath = args[0];
        try {
            helper.run();
        } catch (Exception e) {
            System.out.println("ERRO " + e);
            System.out.flush();
        }
    }

    private void run() throws Exception {
        if (tryUhid()) {
            System.out.println("UHID-OK");
        } else {
            initInjector();
            System.out.println("INJECT-OK");
        }
        System.out.flush();

        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, "UTF-8"));
        String line;
        while ((line = in.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty()) continue;
            try {
                handle(line);
            } catch (Exception ignored) {
                // Um comando ruim não derruba o mouse inteiro.
            }
        }
        // O app fechou a conexão: solta os botões e some com o mouse virtual.
        buttons = 0;
        if (uhid != null) {
            try { sendReport(0, 0, 0); } catch (Exception ignored) {}
            try {
                ByteBuffer destroy = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN);
                destroy.putInt(1); // UHID_DESTROY
                uhid.write(destroy.array());
                uhid.flush();
                uhid.close();
            } catch (Exception ignored) {}
        }
    }

    private void handle(String line) throws Exception {
        String[] p = line.split(" ");
        char cmd = p[0].charAt(0);
        switch (cmd) {
            case 'S':
                if (p.length >= 3) {
                    screenW = clampInt(Integer.parseInt(p[1]), 320, 7680);
                    screenH = clampInt(Integer.parseInt(p[2]), 240, 4320);
                    x = screenW / 2f;
                    y = screenH / 2f;
                }
                break;
            case 'C':
                x = screenW / 2f;
                y = screenH / 2f;
                if (uhid == null) injectMove(0, 0);
                break;
            case 'M':
                if (p.length >= 3) move(Integer.parseInt(p[1]), Integer.parseInt(p[2]));
                break;
            case 'W':
                if (p.length >= 2) wheel(Integer.parseInt(p[1]));
                break;
            case 'D':
                setButton(0, true);
                break;
            case 'U':
                setButton(0, false);
                break;
            case 'R':
                setButton(1, true);
                setButton(1, false);
                break;
            default:
                break;
        }
    }

    // ================= Mouse virtual (UHID) =================

    private boolean tryUhid() {
        try {
            FileOutputStream out = new FileOutputStream(uhidPath);
            // struct uhid_event { __u32 type; struct uhid_create2_req }
            // create2: name[128] phys[64] uniq[64] rd_size u16 bus u16
            //          vendor/product/version/country u32, rd_data[...]
            // Manda só até o fim do descritor (o kernel aceita truncado).
            ByteBuffer b = ByteBuffer.allocate(4 + 128 + 64 + 64 + 2 + 2 + 16 + HID_DESCRIPTOR.length)
                    .order(ByteOrder.LITTLE_ENDIAN);
            b.putInt(11); // UHID_CREATE2
            putFixed(b, "LilMouse", 128);
            putFixed(b, "lil-controller", 64);
            putFixed(b, "", 64);
            b.putShort((short) HID_DESCRIPTOR.length);
            b.putShort((short) 3); // BUS_USB
            b.putInt(0x4C47);      // vendor qualquer, sem fingir ser marca alheia
            b.putInt(0x0001);      // product
            b.putInt(1);           // version
            b.putInt(0);           // country
            b.put(HID_DESCRIPTOR);
            out.write(b.array());
            out.flush();
            uhid = out;
            sendReport(0, 0, 0); // primeiro relatório: acorda o cursor
            return true;
        } catch (Exception e) {
            uhid = null;
            return false;
        }
    }

    private static void putFixed(ByteBuffer b, String s, int size) throws Exception {
        byte[] bytes = s.getBytes("UTF-8");
        int n = Math.min(bytes.length, size - 1);
        b.put(bytes, 0, n);
        for (int i = n; i < size; i++) b.put((byte) 0);
    }

    /** Um relatório HID por escrita — juntar vários numa escrita só perde eventos. */
    private void sendReport(int dx, int dy, int wheel) throws Exception {
        ByteBuffer b = ByteBuffer.allocate(4 + 2 + 4).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(12);          // UHID_INPUT2
        b.putShort((short) 4); // tamanho do relatório
        b.put((byte) buttons);
        b.put((byte) clampInt(dx, -127, 127));
        b.put((byte) clampInt(dy, -127, 127));
        b.put((byte) clampInt(wheel, -127, 127));
        uhid.write(b.array());
        uhid.flush();
    }

    // ================= Comandos =================

    private void move(int dx, int dy) throws Exception {
        if (uhid != null) {
            // O relatório só aguenta -127..127 por vez: fatia movimentos grandes.
            while (dx != 0 || dy != 0) {
                int sx = clampInt(dx, -127, 127);
                int sy = clampInt(dy, -127, 127);
                sendReport(sx, sy, 0);
                dx -= sx;
                dy -= sy;
            }
        } else {
            injectMove(dx, dy);
        }
    }

    private void wheel(int amount) throws Exception {
        if (amount == 0) return;
        if (uhid != null) {
            while (amount != 0) {
                int s = clampInt(amount, -127, 127);
                sendReport(0, 0, s);
                amount -= s;
            }
        } else {
            injectScroll(amount);
        }
    }

    private void setButton(int bit, boolean down) throws Exception {
        int before = buttons;
        if (down) buttons |= (1 << bit);
        else buttons &= ~(1 << bit);
        if (buttons == before) return;
        if (uhid != null) {
            sendReport(0, 0, 0);
        } else {
            injectButton(bit, down);
        }
    }

    // ================= Modo reserva (injeção) =================

    private void initInjector() throws Exception {
        Class<?> serviceManager = Class.forName("android.os.ServiceManager");
        Method getService = serviceManager.getMethod("getService", String.class);
        Object binder = getService.invoke(null, "input");
        Class<?> stub = Class.forName("android.hardware.input.IInputManager$Stub");
        Method asInterface = stub.getMethod("asInterface", Class.forName("android.os.IBinder"));
        inputManager = asInterface.invoke(null, binder);
        injectMethod = inputManager.getClass().getMethod("injectInputEvent",
                Class.forName("android.view.InputEvent"), int.class);
    }

    private void injectMove(int dx, int dy) throws Exception {
        x = clampFloat(x + dx, 0, screenW - 1);
        y = clampFloat(y + dy, 0, screenH - 1);
        boolean leftDown = (buttons & 1) != 0;
        inject(leftDown ? MotionEvent.ACTION_MOVE : MotionEvent.ACTION_HOVER_MOVE,
                leftDown ? MotionEvent.BUTTON_PRIMARY : 0, 0f);
    }

    private void injectButton(int bit, boolean down) throws Exception {
        int button = bit == 1 ? MotionEvent.BUTTON_SECONDARY : MotionEvent.BUTTON_PRIMARY;
        long now = SystemClock.uptimeMillis();
        if (down) downTime = now;
        inject(down ? MotionEvent.ACTION_DOWN : MotionEvent.ACTION_UP,
                down ? button : 0, 0f);
        if (!down && bit == 0) {
            // Depois de soltar, volta a "pairar" pra tela saber onde o cursor ficou.
            inject(MotionEvent.ACTION_HOVER_MOVE, 0, 0f);
        }
    }

    private void injectScroll(int amount) throws Exception {
        inject(MotionEvent.ACTION_SCROLL, 0, amount);
    }

    private void inject(int action, int buttonState, float vscroll) throws Exception {
        long now = SystemClock.uptimeMillis();
        if (downTime == 0 || action == MotionEvent.ACTION_DOWN) downTime = now;
        MotionEvent.PointerProperties[] props = new MotionEvent.PointerProperties[1];
        props[0] = new MotionEvent.PointerProperties();
        props[0].id = 0;
        props[0].toolType = MotionEvent.TOOL_TYPE_MOUSE;
        MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[1];
        coords[0] = new MotionEvent.PointerCoords();
        coords[0].x = x;
        coords[0].y = y;
        coords[0].pressure = (buttons & 1) != 0 ? 1f : 0f;
        coords[0].size = 1f;
        if (action == MotionEvent.ACTION_SCROLL) {
            coords[0].setAxisValue(MotionEvent.AXIS_VSCROLL, vscroll);
        }
        MotionEvent event = MotionEvent.obtain(downTime, now, action, 1, props, coords,
                0, buttonState, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0);
        try {
            injectMethod.invoke(inputManager, event, 0); // modo assíncrono
        } finally {
            event.recycle();
        }
    }

    private static int clampInt(int v, int min, int max) {
        return v < min ? min : (v > max ? max : v);
    }

    private static float clampFloat(float v, float min, float max) {
        return v < min ? min : (v > max ? max : v);
    }
}
