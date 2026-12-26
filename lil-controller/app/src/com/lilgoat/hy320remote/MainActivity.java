package com.lilgoat.hy320remote;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.os.PowerManager;
import android.provider.OpenableColumns;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.net.wifi.WifiManager;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.FileInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.SecureRandom;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final int BG = 0xFF0B0B10;
    private static final int CARD = 0xFF1B1B24;
    private static final int CARD2 = 0xFF23232F;
    private static final int BTN = 0xFF262633;
    private static final int BTN2 = 0xFF2E2E3D;
    private static final int BORDER = 0xFF343444;
    private static final int ACCENT = 0xFF8B5CF6;
    private static final int ACCENT2 = 0xFFD946EF;
    private static final int TEXT = 0xFFF5F5F8;
    private static final int MUTED = 0xFFA3A3B2;
    private static final int GREEN = 0xFF34D399;
    private static final int AMBER = 0xFFFBBF24;
    private static final int RED = 0xFFF87171;

    private AdbClient adb;
    private AdbClient adbRaw;
    private AdbClient adbMouse;
    private volatile AdbClient.RawStream rawStream;
    private volatile boolean injectorMode = false;

    /** Injetor de teclas (dex) p/ aparelhos onde o SELinux bloqueia /dev/input (ex.: IZY01). */
    private static final String INJECT_JAR_B64 =
            "UEsDBBQAAAAIAMCajl0xdglSnQYAAIwLAAALABwAY2xhc3Nlcy5kZXhVVAkAAwhsIGsIbCBrdXgLAAEEAAAAAAT+/wAAbZZfbBtF"
            + "Hsd/s7v2Out1st60SRp6YNyGS2kSp2nTpEnhStOA3DqA0jZSC5y09o6bJfba8dpOCncVd0iI0x0gkBCIB8SfSvSBk+4BCYQELyDB"
            + "A0Lonu8kTj0kHorE0x1ISPCd2bXjAht98vv5N7+Z+c13Z3fH5dvG9OF5mvlmM3HwAnFr6fXZN+yx9NqNT55nf3nyrb8liepEtL12"
            + "xKbo+tQgWqIwvgf8gRGJxi9hVdj3FKJh2C9gEaKnEfyvTnQN9rE40Z/B0+Cv4DnwKngdXAXXwDvgffAh+Aj8G3wH0hhjEtwHfg8e"
            + "By+Aq+Bd8Dm4Dv4PkgmiO8ACWAOPgBIogwBsgcfAs+BN8B74AHwNfgDDfUS3gQkwDebACXAanAcO4GALXAFPgefAi+AVcBX8HbwL"
            + "PgSfgs/Bv8B1cANAHooBTEcmSIF+MAAskKZQ10GwC+wGQxRqOxJpPwpuAXvBbSAL9oH9YIzC+yGukXg4F4t+90VzZxCPR/OLy4h8"
            + "ka9H9UzAT0Z1HYnyrZ58UefxKEfUeioe1rIryslEfgHx2yPf7fErPf5Ij9+Mh+vZ3TPXSJTTjypvlfokaEZag+ZJaGrIXAV/E9IO"
            + "0JzUgdHv5JqTsl2Xagur06LUw4zmMGhS2n5akFpoNCVtH01HehyTNkb3SE3C+QYwQ07qYtFRadN0XFqd7pYa9cu8NOq9U1qd7pJ6"
            + "xWmWwr3AIo3FpYF/YOgXw+GxPk1W/FUs1CabipGt2wn7e9uwk4MmY/oX2n+060rMIiWepnZKjJBOMWJy3BuxcMy61S+rTyKqgW8R"
            + "/1rsI+MAbVpi9aaxF1Xvt4bkqkfZIfKnk9hnpjFKRxAflnGb+dNDUfS3sqfMVsalr5CpiBGEHVUPyhGmFVP2FjOIvpYBawn9TNrL"
            + "NCpCgv2ZIdx9k40qh2WfDDOpyBSM+xvyM31oE798K4HKs0ynrNJHRZVRPaNjF9QzMWT4VhytpjKvXIFvyxp8yxI7Q51XVRr/dlS9"
            + "A6Ol0cNUbPVeTVE3LXGfDe32Mft/9vBcq4/uVRRdRNFLGVdYcVM+ScmEPXa4OEb7Vodp8wSjl5fM+Epc9E+hXfq6WNtrSjfjPlNb"
            + "0boZ6orayRh/e9/5KOekqawosU6O8MOc2PgrKaWoKpTV0jQaE+scpHOofReeb9/ajZqxNuiyD+qFuih0gJ74sZ/aqPa8uPcs9Rm7"
            + "U5X3XOxpk9HEGbZnwGNDA8we2L74sXfmpYveP19iafy2WDrNBgeivWhF74/OO6NjFblPh7v7VZG5Q/JJYN2snUtEEpFNRnaE4sc9"
            + "32veTdry6mqGWJ6UfIFSef9RXmrWGlOPOm2H2GliBVIKeTIKnZZF0gqn80gvFEgt4N9IwfHdRs1zc7Ugd/Zy0OTVpUqttLFIe7ot"
            + "bY9v5fJ+vdVcbnO/uUjDNzed4ZejhtGC61Ta3kbO8f1a02l6NT93br1R2woWMZOoKufVcidb5TJvcHeVOy5HSbu7LXKSs80Gd6qL"
            + "dMuvhX/Z58GG53f7WN1wJzEdRiqOfym3VHGCoNtXhpa3S7wu6lykwZ5w3m/yS6K73RN8oChEvDmGiT3/klDr57GTLa/i/nyIUGEh"
            + "1E6swcsVjJtb4c31mrtIsdXle05dIO3chQeXia1Rcu00bll4kbJWIHaR7Id+uazBh36l1puCnWLVh4ODdCC6h1PrTsPdchp8yhMy"
            + "T+Wl2iuO70CA/WebrSLZndRaMJU/6flYFu3piZ3ljbZX4lEfijv1OvddSjqB0LFRdkqcFN6mWLnSCtZJL9ca9ztVTolLvCmLpz54"
            + "4frJgBsNSIrnk+XJvbuz/ygmC6W457drG5x0L1iu1puXSas6yFdraEvUnUbAMTvpdbE/Kj4lsEPcgudzigX1ioecZi0UhDSYKpkt"
            + "bIQqX/EqFS+gWNuptDC4NA+U6VV25cqp+cezRae0gcVlF7Iu385OZEu1at2ryK0+Wa25HA0NXuFOwNG47gSTpXVe2gha1SC7UHYq"
            + "AZ/IVj1/0ql72YWZoxPZYN2ZPIROQiS3fORQsejOzBdnjx52D/FjfPpYabY8N+POlWZLzuyxeXcWo7Z5I8B06DQ/NTM1M+nydvaP"
            + "+HCxE3vZSEq+dv70hPalzoxrOuv7TpfvjGeMm98pnXfRNWPnPNL7ruqcUUVO55yq0s5ZVaOd86o4C3XOrHHaObeyTJgjzq5q5Itv"
            + "MLOi8wiSlUw4lzjbahnaqTXyxTdctUJf1BqP4uL7TlFcnKl/AlBLAQIeAxQAAAAIAMCajl0xdglSnQYAAIwLAAALABgAAAAAAAAA"
            + "AACwgQAAAABjbGFzc2VzLmRleFVUBQADCGwga3V4CwABBAAAAAAE/v8AAFBLBQYAAAAAAQABAFEAAADiBgAAAAA=";
    /** Lista apps do aparelho (nome, pacote, activity, ícone) rodando nele via app_process. */
    private static final String APPS_JAR_MD5 = "e329519a4131b9c77b1c751fcc1cca1e";
    private static final String APPS_JAR_B64 =
            "UEsDBBQAAAAIABoBkV2AxYLGqBAAALgeAAALABwAY2xhc3Nlcy5kZXhVVAkAA0NSI2tDUiNrdXgLAAEEAAAAAAT+/wAAfZl7cFz1"
            + "dcfPvXcf8u5Kururh72W0Gq1smWwHpb1WFky0cuCRWuj2rLAcgBf7V5JF6/urveuhBQIwSEUkhAIrZsSoGkgQEhDCaWdKdM2ndJm"
            + "MtOENJmGP8hM6AyUlkzLZGgmZZqmM/R7fve38vqRSPPROff8fvf3OL9zzr2rzZmbgb6DKZp5tPf90W8PmD/53w/1f3nrfm3j578a"
            + "+0dP2zdevYaoSESbCwMRkj+/bCV6hVz7IZDSiAYh4x6iKORTPqJjkAN+IhXy2R1EbzQQvQvZj1F4pGFwCEyDDJgDC8AAReCAu8Dd"
            + "4F5wHjwAPgseAY+BC+AZ8BJ4Bfwl+GvwGvgu+B74J/Bj8Cb4BWjEAkfBbeA8eB78APwc7MQaD4GToAi+BF4E/wDeAf5Gor1gBiyB"
            + "+8GT4BXwOvhX8CGobSJKgAFwCzgLPgWeAC+BH4L/BGozUQwcBLMgC7bABfA8+CvwffBT8A74N/A++AD8N/g1+Ah4dxLVgBCIgEaw"
            + "C3SDSXALKIPz4FFwATwDvgXeBL8ETbuIJsDHQQ6sg0+Dz4HHwBPga+BV8PfgdfAT8B74APwfUGNE9aAN7AU9YBhMgFMgDzbBA+AR"
            + "8GXwHHgJvAZ+AN4Eb4P3wH+BXwF1N/YGYiAJDoARMAFuAEfBIjgDHLAJzoNHwBPgafA8+Db4LvgheAu8D34NfC1EYdAMEmAfGAAT"
            + "YBbcCm4HJrDBBkAoUwjUgjC5cY8QIaQLtXEugHaQAB0gCTrBHrAXdIF94FpwHdgPukEP6AV94ADoBwc5l8jNsSEwzDkHRmT+jYIx"
            + "cBhcDz4GxsEEmARTYBocATeAG0Ea3ARmyc3Vk+AUWASnwcfBbSAgcz6FTQalPh52963K6zqps12X+o3Q66U+V2W/FTpcTj5p3y19"
            + "yDrCUPQ7Ax3hRFxw8mFXtsm5dkud+zdLH/O8MenrsuyflP1bpc7rqej3yHlZ/4zs3yn7N0n9YTl+pxx/t9QvVOm8hhapPwW9UZ5v"
            + "SvbZU7VHPu9n5Rr43F+U814n543Is6/oB6TOZ3NQ6jdL/S9w73Gp/x30Oam/XqW/UdXnp1V2Xs/vSP1nVfoHVX3+B/qJyryRi/aa"
            + "iBsnA3I9t0hd59ot9ZYqPRlx9zJYta+hqnPkGN4fuajPSZ+MyD5eeOH3IP1UQ5aQKn1WyE66IOUTvC5pZ/mokK30h0JW2jvp68Q5"
            + "66c7iONYpXXiuK2jeeI4rUcLn59CZSHddr5+hjiu2ugocd620OOQHmS3R0gP2UL6hPTCrknpEbKZ8kJ20pqQTXSXkP30iJDX0e/L"
            + "fk8KWUNPE+fGHnG/D6taEut1xwsicp4jzpeEuK5Fdt4nZCM9yOeAClIUcgc5Qsbpj4nrU4foH0HEbwjZTs8S16udtCn26Y4f25Z9"
            + "9Cd8lrj+hJB76Cni2FXpMSGj9E1ya92LxPkYoruF3E2fFLKF7pXy00IO0P3EuarS54SspW8Jv9YJ2SH3m5TzJ7HTe4jzSqGzQnqp"
            + "IGQPnROyl7aE3E8PC6nRF4VsoK8KeZBeELKRviFklP6UOB/d8feguqwKGZPS3U8XPPMHQl5LXyPO0yh9RsgD9ICQYfq8kG77tXK8"
            + "6+CJL3As487nifN4Pz0kZD19ibieu/36oJ0R0u1/ABHlEbKNPkVc63upJKROfyRkK70s4sv94XrVF+Z4JvobFJKF1kqeEDx1seZx"
            + "++tos2S7Jn5Ru3T3udWmpKhNTZHdp5KuBpR6hefQRH1+QndrfoRmVJVmNI3seA9WElDrVYUUMc9XdXdNRf06kUV+WPn6Wd19bkRo"
            + "xKfBVy1KgCJqR8cQxujALkNKJGrHx6B1JIZhG0UkhJQ29GpRgaeTkvoQRgp5Yl4Dq0vScU9ItePjmD+pDyMfQj6772MU8YV8bb52"
            + "svW9sAV87mwJXyNWFIMlSuPKqTP11KjS+KmlOjq1pFNCDaK1DntcgivseD3GPBUPIgZrqTiuk74nDA8owk+v6u7zJwpvRZU4VnKQ"
            + "VCWkRuGZi3rttm5j1SqF1LDKOavgPBT6W92tmTG0jHh5fUtKLUXVM3Sur4ESSkhJaGEqxpswS8RjH99JR5J2vBm1MuGNYaW7McqS"
            + "GqKodpLs8Si1n7B1rke23oKWkDfSfi6+C/Ed8oa9YRkD+/l8lHi/B5LP8vu6+x4RRSTa8X7sDecRflm344PQQxiLnzIBNaVifVpC"
            + "24N5h9ESgc+7EbMB9ZzOORvAdQpZyvfpfF98BL1s/RCPooU1v/CbRj/GfLdjxPkzAdRVheYVP8ZKKWGhlfQ22ALKYWWHvI7jOqR0"
            + "qf72mKbSvGcHndOD4vxTnj00ooTouNdHKW+NkHY8glFDyrwZoOMnVdj9NL8MfVmlLu24z0spXxBnEqacGvKd0/0iXvzZlMI7HeK5"
            + "fLxjjpiUr4bmwTk9wL2UJPaH+PSFffwsCqHvPlF/PeJdrJn9qcRvUOK9Iv755x2dxDPjnHiLConnU53IQzdH/v2yHKmFf/j6P2D/"
            + "oqh9PoopOURACD6147XIdFvfjxMKBW19DypgKNj+ZxGcQBfHlqYkY96vIPIHG2I04w96bP0w5g/V2PE+upUCNaka7F2/XtjaH4qk"
            + "Dz6uUZf3TY9H6XrXv5Lyn6i0BiPtM8GgsoRTObh7BzVhUefi+9izQZzEaHJ8mM6MYg3Is68HQ4HKmmJ0njrakcl9nRRUQsGOODIY"
            + "fb5JoUBboI9GAhp2WdJv5N6Bkj4NGQimgk2wHREjtAVx7i9zZHioFJ+FzwLKiPL+R6W+DM/9Xh0lAh3wx7V4B90bqJE1xYfg/pCf"
            + "GcVIOKIeRhTOkF/leLFxGn0YOYVcnfH7EaMDeDMO+RM4yRnNr7aXhxu83KJ0aTEcVbEvTX1+PqeYfwUnn2Bv+FvIrTp8hjHtd8X+"
            + "eJQYfVnUHLZHNN4pW9v8UWR0VtzNLS2eaFXNulPcPecJiTt5dL6vz89r6kUkzPDc2jIqgA+jxTRTagn/tWidIM6Jo2Lckj4pJb+3"
            + "B7SUFhd+hE1r0+DHAfhx2kPzg5AnNaynRuTijE9TUbOV5Dg+0Q+GtFL8Bozf9Ra/LxT51RpnPYV5EuTmOokT45XyTH4x00Exk1/M"
            + "hFE8GmLQK3bIeT9OUeQp14NxmvFqCtvm5HWkExbvJZYBrEbc14dKFhDWPur63pI/IuoHiWpyDb/nCEsrtDoaUjljUiq/aQxB21To"
            + "pucWrbfHlLC+OdvdvbjYTU8rMNIX8PfUg9bY2OLmGD2Ji/3PbdJtCtVl/vmF52fv/MXsPR/h2VqH520dYoITcfPwi+rms93KrobF"
            + "tx9UmvWPZtXNP0c9proPLCWqzyq762eVBn1z8fCi0lA/Ozv7nc8vfqTsqlciOj/KRW53S1m5ViVJ/Crkfh7g6xR+NaGr25+FVFFd"
            + "SNr5nmFxPUwXP08p5L4H8/Ug/vL1kLzupCGRF6r85XECeA4E5X26lGE5RxJ39G/f2ylkH3agkPsZg+WAlCl5Dz8ld0tba9W7BUt+"
            + "f1C6SOmmmrFs3rKt8vXkG3Olev0oea4f3bdAOyaO3zB5Rwo/VDtRLDoZyyn33GlsGKRMkTrFpEmZISVNaprJkJbOZEi5iRRUg0zl"
            + "nuSBUQpsX42SmpkiLcP3Z9LkyaT5vgz+qJmbAF/Ajj8Z2pkx7FypYOV6swW7bNrl3rQQeOe4oqW41juRLVsbVnkrbS8XRil51S7F"
            + "Yt7KGmWrYLu94lfrddx0CvkN0+2RuKJHyXR6JxzHLB81bGPFLI1Sx1X7TBXsZWtlvSSmG6XOq3biudZLWdNJzq+aa+Yotf32bqPU"
            + "td1hpWQUV62s0ztpldeMYnKqsFZEZ2emUFozytWbu7InL22Udv2mHldtmjLsDcOpdu12U65k3GUs5c3eaamMUsN2r4LTm5607By7"
            + "qnHbul628r2ThmMODYxS66Xmacsp5o2to2a5hNHZwTkjv2Gd7TVsu1AWDu09YmfzBceyV9BrtZAbpWuu0ilt22ZpKm84Ds9xZfsJ"
            + "a8U2yuslrDd2leb51VLhLocPhQO/1yr0Tm6VzYlSydi6eb1cXC+fKJdMY22UmrY7XGpv3LbPlSx727zTNecNe6V3atUonTDPrZt2"
            + "1ty+YbvFyJbZbeFqs7ud6p5HNrNm0Q2zaJWZ00UEqF5lzBTsFc6gi5ZjhRPr2VXXjVUjRaq63Lx0p5ktX2rDZixbBNHltsl1Ky9O"
            + "+5LuW07ZXNv2pbCVzOU8xuVUccql9Wy5UOKDuLJD5YzlpkWQiGNwa0pTlXmqkOdbxBaar2p3Lr9hrQhHi7mvbh9DMF+0p3Eibu9d"
            + "VdaMZZ81czcazupRTh/9kibnoutcSyFrcI7UV9nEbZcZxsgzf2ruCCkL5F1Ip7nMLqBCLqA4eha4RKoLi+S55cjkHCmLpC7CvMi1"
            + "VDlN6ulJipy+Mmyip69yrJcYK+e6+/RvOYigkc1yqckbKw6FjKrSS5qRy8GUy4kiOWeUV9E7l5syEIyF0hbtlaneIwtcT3GtJz1n"
            + "ZM+imMqSmjxRXl+iWKWj5fYzxOn1HJ1IH6P4ZW1ZOXpPZuLksakbjxynfb+xx5GJY5MTU7N3bHfdVelacHpOmKUNK1tZCPmMYtG0"
            + "c1RvXProwJYcTq/SspE1yZdFqk6UyZvNm4ZN/qwba6xwDJkUlcp8Ib1iF0rmFOoe1WRlwWbNLhuW7VCwos2aWxTKolyUTbckkz9n"
            + "2g6cTAGpTBct8nDlpWCl/k4ODVAdKkkhh6ncgyQfiouRd8i7nF93Vsm/XCgdM9Yw/YpZFkFBTdCmzWweC8xVpSKFq+zuwVNAmJaN"
            + "9XyZgqzLicmPCw502gGlqrOrOqJdTMuDziGv1kx4b36raDqin/S7uF0u3L9qOMfMzTJ5LHiFanCQC0Z+He627I3CWcxpOUfWivBI"
            + "jSVzkkJ5Y8nMT9i5tLhFXOHhSUFstJzGM2jz5mXy5U17BWHpy4s8JM8aPE4em5cXtM270nCBgXIME08ftgu2yFjrE2YuwyOSVljH"
            + "6RbdoKWgVMT+AjjScnlL6N4iV33S8ESgRpT40pb7BiNfVSwszF8ys1tZdmDJxDMPk4ZKlYc9HuRU6/ASc9Py7GuRUhMi9Sz2+g5c"
            + "ThbWbTiY1Yzcj1Mo4SDcUaatEnnxOLXYsr7kuL4NlgvbjzKqKVdiBeaTCPiSiE8PbGvk3RA+9wvBzhOKQ19R7r13OnV3Ygl7R4Yk"
            + "DiXg3MT+BAe1lReJ0r2GOERDyURaOCYacaLd2VUze9ZZX3MSh5YRl+b+xJpldxtFK3Gof2h/wlk1ug/gJk6s3PLAgaWlXH9qaXDo"
            + "YO6AOWL2jWQHl4f7c8PZwawxOJLKDWLUDbPkYDrclOrp7+nvzpkbiU+S2qS8pMR2qM3q7R66oFyj7sR1i7d5rHmm+dbmw81edRcb"
            + "lJ1xt8XfrKDtcHMGtDf78I6s0n33eV5sUF6LvxtVlIcaFH51DmgP3ed5Oaacv8/zo5gSeLhJCfwM8keQ39mp7Hi8VQm80Qy9QbyH"
            + "N+Pl+xqwt1W+n7e67/ETra7+uPz/3uU/mpT8HcvLre47+wut7vc3LPWqzxkVWfk+l8evfKer0cXvdfkzR+W7Xf5fU+X7XR9d/I5X"
            + "ibvfifH3vJrU+X+Oiu7+r5j/d6nG3bn4e2BP3B2L98lfmPE4/D9NTXfn5v35pJ3/38kL57Xy98//D1BLAQIeAxQAAAAIABoBkV2A"
            + "xYLGqBAAALgeAAALABgAAAAAAAAAAACwgQAAAABjbGFzc2VzLmRleFVUBQADQ1Ija3V4CwABBAAAAAAE/v8AAFBLBQYAAAAAAQAB"
            + "AFEAAADtEAAAAAA=";

    private static class AppEntry {
        final String label, pkg, activity;
        final Bitmap icon;
        AppEntry(String label, String pkg, String activity, Bitmap icon) {
            this.label = label; this.pkg = pkg; this.activity = activity; this.icon = icon;
        }
    }

    private final ExecutorService io = Executors.newCachedThreadPool();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private TextView status;
    private TextView statusDetail;
    private View statusDot;
    private TextView mediaTitle;
    private TextView mediaPos;
    private Button playPauseBtn;
    private TextView mediaTitle2;
    private TextView mediaPos2;
    private Button playPauseBtn2;
    private EditText ipField;
    private EditText textField;
    private LinearLayout devicesList;
    private TextView discoveryStatus;
    private Button scanBtn;
    private LinearLayout appsGrid;
    private TextView appsStatus;
    private Button appsRefreshBtn;
    private EditText appsSearch;
    private final List<AppEntry> currentApps = new ArrayList<>();
    private volatile boolean scanning = false;
    private volatile boolean appsLoading = false;
    private volatile String connectedIp = "";
    private volatile String connectedLocale = "";
    private volatile String appsLoadedForIp = "";
    private volatile boolean polling = false;
    private volatile int lastState = -1;
    private volatile String connectedModel = "";

    // ================= Enviar arquivos (alta velocidade) =================
    private static final int REQ_PICK_FILES = 41;
    private static class SendItem {
        final Uri uri; final String name; final long size;
        SendItem(Uri uri, String name, long size) { this.uri = uri; this.name = name; this.size = size; }
    }
    private final List<SendItem> sendItems = new ArrayList<>();
    private LinearLayout sendList;
    private TextView sendDest;
    private TextView sendStatus;
    private TextView sendLog;
    private ProgressBar sendProgress;
    private Button sendBtn;
    private Button cancelSendBtn;
    private CheckBox installApkCheck;
    private volatile boolean sending = false;
    private volatile FileSender currentSender = null;
    private volatile boolean sendCancelled = false;

    private final List<View> tabPages = new ArrayList<>();
    private final List<LinearLayout> tabButtons = new ArrayList<>();
    private final List<TextView> tabIcons = new ArrayList<>();
    private final List<TextView> tabLabels = new ArrayList<>();
    private final List<View> tabIndicators = new ArrayList<>();
    private final List<Integer> navTabIndices = new ArrayList<>(); // abas visíveis na barra inferior
    private View headerView;
    private View bottomNavView;
    private int currentTab = 0;

    // ================= Modo mouse =================
    // Índices das abas: 0 Controle, 1 Mouse, 2 Mídia, 3 Apps, 4 Enviar, 5 Teclado, 6 Mais.
    // Na barra inferior só vão Controle, Mouse, Mídia, Apps e Mais (5 itens grandes);
    // Enviar e Teclado moram na grade grande da aba Mais.
    private static final int TAB_MOUSE = 1;
    private static final int TAB_APPS = 3;
    private static final int TAB_ENVIAR = 4;
    private static final int TAB_TECLADO = 5;
    private static final int TAB_MAIS = 6;
    private volatile AdbClient.RawStream mouseStream;
    private volatile boolean mouseStarting = false;
    private volatile int mouseMode = 0; // 0 = não sei ainda, 1 = cursor de verdade, 2 = modo reserva
    private TextView mouseStatus;
    private Button mouseHoldBtn;
    private Button mouseDpadBtn;
    private Button mouseExpandBtn;
    private LinearLayout mouseSensPanel;
    private boolean mouseDpadMode = false;  // touchpad vira D-pad (arrastar = setas, toque = OK)
    private boolean mouseExpanded = false;  // esconde cabeçalho e barra inferior p/ touchpad gigante
    private float dpadAccX = 0, dpadAccY = 0;
    private float mouseSens = 1.6f;
    private boolean mouseHold = false;          // botão "Segurar" ligado
    private boolean mouseGestureHeld = false;   // dedo segurando (toque longo)
    private final ExecutorService mouseIo = Executors.newSingleThreadExecutor();
    private double pendingDx = 0, pendingDy = 0, pendingWheel = 0;
    private boolean mouseFlushScheduled = false;
    private final List<String> pendingMouseCmds = new ArrayList<>();
    private long mouseDownAt = 0, mouseTwoDownAt = 0;
    private float mouseLastX = 0, mouseLastY = 0, mouseCentroidY = 0, mouseMoved = 0, mouseTwoMoved = 0;
    private boolean mouseTwoFingers = false, mouseLongFired = false;
    private final Handler mouseHandler = new Handler(Looper.getMainLooper());
    private final Runnable mouseLongPress = () -> {
        // Segurar o dedo parado aperta o clique: aí é só arrastar e soltar.
        if (mouseHold || mouseTwoFingers) return;
        mouseLongFired = true;
        mouseGestureHeld = true;
        vibrate();
        mouseCommand("D");
        if (mouseStatus != null) {
            mouseStatus.setText("Clique segurado — arrasta pra mover e solta o dedo pra largar.");
        }
    };

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        adb = new AdbClient(this);
        adbRaw = new AdbClient(this);
        adbMouse = new AdbClient(this);
        mouseSens = getSharedPreferences("remote", MODE_PRIVATE).getFloat("mouse_sens", 1.6f);
        SharedPreferences prefs = getSharedPreferences("remote", MODE_PRIVATE);
        String ip = prefs.getString("ip", "");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(bgGradient());
        root.setPadding(dp(16), dp(14), dp(16), dp(10));

        headerView = buildHeader();
        root.addView(headerView);

        FrameLayout content = new FrameLayout(this);
        LinearLayout.LayoutParams contentLp = new LinearLayout.LayoutParams(-1, 0, 1f);
        contentLp.topMargin = dp(10);
        root.addView(content, contentLp);

        tabPages.add(tabPage(buildControleTab()));
        tabPages.add(buildMouseTab()); // sem rolagem: a área é o touchpad
        tabPages.add(tabPage(buildMidiaTab()));
        tabPages.add(tabPage(buildAppsTab()));
        tabPages.add(tabPage(buildEnviarTab()));
        tabPages.add(tabPage(buildTecladoTab()));
        tabPages.add(tabPage(buildMaisTab(ip)));
        for (View page : tabPages) content.addView(page, new FrameLayout.LayoutParams(-1, -1));

        bottomNavView = buildBottomNav();
        root.addView(bottomNavView);
        setContentView(root);
        selectTab(0);
        startDiscovery(true);
        handleShareIntent(getIntent());
    }

    // ================= Header =================
    private View buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView logo = new TextView(this);
        logo.setText("LC");
        logo.setTextSize(17);
        logo.setTypeface(Typeface.DEFAULT_BOLD);
        logo.setTextColor(TEXT);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(gradient(ACCENT, ACCENT2, 16));
        logo.setElevation(dp(6));
        header.addView(logo, new LinearLayout.LayoutParams(dp(52), dp(52)));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, -2, 1f);
        colLp.leftMargin = dp(14);
        header.addView(col, colLp);

        TextView title = text("Lil Controller", 23, TEXT, true);
        title.setPadding(0, 0, 0, dp(3));
        col.addView(title);

        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackground(roundStroke(CARD, 999, BORDER));
        pill.setPadding(dp(10), dp(4), dp(12), dp(4));
        statusDot = new View(this);
        statusDot.setBackground(round(RED, 999));
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(8), dp(8));
        dotLp.rightMargin = dp(7);
        pill.addView(statusDot, dotLp);
        status = text("Desconectado", 12, MUTED, false);
        status.setPadding(0, 0, 0, 0);
        status.setSingleLine(true);
        status.setEllipsize(TextUtils.TruncateAt.END);
        pill.addView(status, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(pill, new LinearLayout.LayoutParams(-1, -2));
        return header;
    }

    // ================= Tabs =================
    private ScrollView tabPage(LinearLayout inner) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        inner.setPadding(dp(2), dp(2), dp(2), dp(14));
        scroll.addView(inner, new ScrollView.LayoutParams(-1, -2));
        return scroll;
    }

    private LinearLayout tabInner() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout buildControleTab() {
        LinearLayout page = tabInner();

        // Compact media card
        LinearLayout media = card();
        LinearLayout mediaTop = row();
        mediaTop.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout mediaTexts = new LinearLayout(this);
        mediaTexts.setOrientation(LinearLayout.VERTICAL);
        mediaTitle = text("Nada tocando", 16, TEXT, true);
        mediaTitle.setSingleLine(true);
        mediaTitle.setEllipsize(TextUtils.TruncateAt.END);
        mediaTexts.addView(mediaTitle);
        mediaPos = text("Toque em Mídia para os controles completos", 12, MUTED, false);
        mediaTexts.addView(mediaPos);
        mediaTop.addView(mediaTexts, new LinearLayout.LayoutParams(0, -2, 1f));
        media.addView(mediaTop);
        LinearLayout mediaRow = row();
        mediaRow.setGravity(Gravity.CENTER);
        mediaRow.addView(mediaBtn("-10s", 89, 48));
        playPauseBtn = mediaBtn("▶", 85, 48);
        playPauseBtn.setBackground(gradient(ACCENT, ACCENT2, 16));
        playPauseBtn.setTextSize(18);
        mediaRow.addView(playPauseBtn);
        mediaRow.addView(mediaBtn("+10s", 90, 48));
        media.addView(mediaRow);
        page.addView(media);

        // D-pad
        LinearLayout dpad = card();
        dpad.setGravity(Gravity.CENTER_HORIZONTAL);
        dpad.addView(centered(keyBtn("▲", 19, 72, true)));
        LinearLayout mid = row();
        mid.setGravity(Gravity.CENTER);
        mid.addView(keyBtn("◀", 21, 72, true));
        Button ok = keyBtn("OK", 23, 78, false);
        ok.setBackground(gradient(ACCENT, ACCENT2, 999));
        ok.setTextSize(19);
        ok.setTypeface(Typeface.DEFAULT_BOLD);
        mid.addView(ok);
        mid.addView(keyBtn("▶", 22, 72, true));
        dpad.addView(mid);
        dpad.addView(centered(keyBtn("▼", 20, 72, true)));
        page.addView(dpad);

        // Main grid
        LinearLayout main = card();
        main.addView(buttonRow(new String[]{"↩ Voltar", "⌂ Home", "⚙ Ajustes"}, new int[]{4, 3, 176}));
        main.addView(buttonRow(new String[]{"Vol −", "Mudo", "Vol +"}, new int[]{25, 164, 24}));
        main.addView(buttonRow(new String[]{"Canal −", "⏻ Power", "Canal +"}, new int[]{167, 26, 166}));
        page.addView(main);
        return page;
    }

    // ================= Aba Mouse (touchpad) =================
    private LinearLayout buildMouseTab() {
        LinearLayout page = tabInner();
        page.setPadding(dp(2), dp(2), dp(2), dp(2));

        // Fileira de botões redondos no topo (referência), tudo com função real:
        // ajustes do aparelho, Apps, Mídia, Enviar arquivos, buscar no aparelho
        // e velocidade do cursor (abre/fecha o painel discreto abaixo do touchpad).
        LinearLayout topRow = row();
        topRow.setGravity(Gravity.CENTER);
        Button settings = roundBtn("⚙", "Ajustes do aparelho", 50, 22);
        press(settings, () -> key(176), false);
        topRow.addView(settings);
        Button apps = roundBtn("▦", "Apps do aparelho", 50, 22);
        tap(apps, () -> selectTab(TAB_APPS));
        topRow.addView(apps);
        Button media = roundBtn("♫", "Mídia", 50, 22);
        tap(media, () -> selectTab(2));
        topRow.addView(media);
        Button send = roundBtn("⇪", "Enviar arquivos pro aparelho", 50, 22);
        tap(send, () -> selectTab(TAB_ENVIAR));
        topRow.addView(send);
        Button search = roundBtn("⌕", "Buscar no aparelho", 50, 24);
        press(search, () -> key(84), false); // KEYCODE_SEARCH
        topRow.addView(search);
        Button sensBtn = roundBtn("≋", "Velocidade do cursor", 50, 22);
        tap(sensBtn, () -> {
            if (mouseSensPanel != null) {
                mouseSensPanel.setVisibility(mouseSensPanel.getVisibility() == View.VISIBLE
                        ? View.GONE : View.VISIBLE);
            }
        });
        topRow.addView(sensBtn);
        page.addView(topRow);

        // Status curto e discreto (sem cartão grande roubando o touchpad).
        // Tocar nele mostra os gestos.
        mouseStatus = text("Arrasta o dedo no touchpad pra mover o cursor.", 12, MUTED, false);
        mouseStatus.setGravity(Gravity.CENTER);
        mouseStatus.setMaxLines(2);
        mouseStatus.setEllipsize(TextUtils.TruncateAt.END);
        mouseStatus.setPadding(dp(8), dp(2), dp(8), dp(4));
        tap(mouseStatus, () -> toast("Arrastar move · toque clica · segurar arrasta · "
                + "dois dedos rolam · toque com dois dedos = clique direito"));
        page.addView(mouseStatus);

        // Touchpad enorme, com botõezinhos nos cantos de baixo (referência):
        // esquerda = modo D-pad e clique; direita = segurar pra arrastar e expandir.
        FrameLayout padFrame = new FrameLayout(this);
        final TouchpadView pad = new TouchpadView();
        pad.setBackground(gradient(0xFF241B3A, 0xFF100C1A, 26));
        pad.setElevation(dp(6));
        pad.setContentDescription("Área do mouse: arrasta o dedo pra mover o cursor, toca pra clicar");
        padFrame.addView(pad, new FrameLayout.LayoutParams(-1, -1));
        pad.setOnTouchListener((view, event) -> onMouseTouch(pad, event));

        LinearLayout cornerLeft = row();
        mouseDpadBtn = roundBtn("✥", "Modo D-pad: arrastar vira setas, toque vira OK", 46, 20);
        tap(mouseDpadBtn, () -> toggleMouseDpadMode());
        cornerLeft.addView(mouseDpadBtn);
        Button click = roundBtn("↖", "Clique", 46, 20);
        press(click, () -> mouseClick(), false);
        cornerLeft.addView(click);
        FrameLayout.LayoutParams leftLp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.LEFT);
        leftLp.setMargins(dp(10), 0, 0, dp(10));
        padFrame.addView(cornerLeft, leftLp);

        LinearLayout cornerRight = row();
        mouseHoldBtn = roundBtn("✋", "Segurar pra arrastar", 46, 20);
        tap(mouseHoldBtn, () -> toggleMouseHold());
        cornerRight.addView(mouseHoldBtn);
        mouseExpandBtn = roundBtn("⛶", "Expandir o touchpad", 46, 20);
        tap(mouseExpandBtn, () -> toggleMouseExpanded());
        cornerRight.addView(mouseExpandBtn);
        FrameLayout.LayoutParams rightLp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.RIGHT);
        rightLp.setMargins(0, 0, dp(10), dp(10));
        padFrame.addView(cornerRight, rightLp);

        LinearLayout.LayoutParams padLp = new LinearLayout.LayoutParams(-1, 0, 1f);
        padLp.topMargin = dp(4);
        padLp.bottomMargin = dp(6);
        page.addView(padFrame, padLp);

        // Velocidade do cursor: escondida até tocar no botão do topo.
        mouseSensPanel = card();
        mouseSensPanel.setVisibility(View.GONE);
        final TextView sensLabel = text("", 13, MUTED, true);
        mouseSensPanel.addView(sensLabel);
        SeekBar sens = new SeekBar(this);
        sens.setMax(100);
        sens.setProgress(Math.max(0, Math.min(100, Math.round((mouseSens - 0.5f) / 0.03f))));
        sens.setProgressTintList(ColorStateList.valueOf(ACCENT));
        sens.setThumbTintList(ColorStateList.valueOf(ACCENT2));
        updateSensLabel(sensLabel);
        sens.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                mouseSens = 0.5f + progress * 0.03f;
                updateSensLabel(sensLabel);
                if (fromUser) {
                    getSharedPreferences("remote", MODE_PRIVATE).edit()
                            .putFloat("mouse_sens", mouseSens).apply();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        mouseSensPanel.addView(sens, new LinearLayout.LayoutParams(-1, dp(40)));
        page.addView(mouseSensPanel);

        // Navegação grande embaixo (referência): setas, Voltar grande no centro,
        // recentes e Home. Esquerda/direita ficam no modo D-pad e na aba Controle.
        LinearLayout navRow = row();
        navRow.setGravity(Gravity.CENTER_VERTICAL | Gravity.CENTER_HORIZONTAL);
        Button up = roundBtn("↑", "Seta pra cima", 62, 26);
        press(up, () -> key(19), true);
        navRow.addView(up);
        Button down = roundBtn("↓", "Seta pra baixo", 62, 26);
        press(down, () -> key(20), true);
        navRow.addView(down);
        Button back = roundBtn("◁", "Voltar", 86, 36);
        back.setBackground(gradient(ACCENT, ACCENT2, 999));
        press(back, () -> key(4), false);
        navRow.addView(back);
        Button recents = roundBtn("⧉", "Apps recentes", 62, 24);
        press(recents, () -> key(187), false); // KEYCODE_APP_SWITCH
        navRow.addView(recents);
        Button home = roundBtn("⌂", "Home", 62, 26);
        press(home, () -> key(3), false);
        navRow.addView(home);
        page.addView(navRow);

        // Fileira menor: volume, clique direito, teclado e power.
        LinearLayout smallRow = row();
        smallRow.setGravity(Gravity.CENTER);
        Button volDown = roundBtn("Vol−", "Diminuir volume", 54, 13);
        press(volDown, () -> key(25), true);
        smallRow.addView(volDown);
        Button volUp = roundBtn("Vol+", "Aumentar volume", 54, 13);
        press(volUp, () -> key(24), true);
        smallRow.addView(volUp);
        Button right = roundBtn("↗", "Clique direito", 54, 22);
        press(right, () -> mouseCommand("R"), false);
        smallRow.addView(right);
        Button keyboard = roundBtn("⌨", "Teclado", 54, 22);
        tap(keyboard, () -> selectTab(TAB_TECLADO));
        smallRow.addView(keyboard);
        Button power = roundBtn("⏻", "Ligar/desligar o aparelho", 54, 22);
        press(power, () -> key(26), false);
        smallRow.addView(power);
        page.addView(smallRow);
        return page;
    }

    /** Botão redondo da aba Mouse, no visual escuro/violeta do app. */
    private Button roundBtn(String glyph, String description, int sizeDp, int textSp) {
        Button b = actionButton(glyph, BTN);
        b.setTextSize(textSp);
        b.setContentDescription(description);
        b.setBackground(roundBtnBg(false));
        b.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp));
        p.setMargins(dp(4), dp(4), dp(4), dp(4));
        b.setLayoutParams(p);
        return b;
    }

    private GradientDrawable roundBtnBg(boolean active) {
        if (active) return gradient(ACCENT, ACCENT2, 999);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{BTN2, BTN});
        g.setCornerRadius(dp(999));
        g.setStroke(Math.max(1, dp(1)), BORDER);
        return g;
    }

    /** Touchpad vira D-pad: arrastar manda setas, toque manda OK. Tocar de novo volta pro mouse. */
    private void toggleMouseDpadMode() {
        mouseDpadMode = !mouseDpadMode;
        releaseMouseButtons();
        if (mouseDpadBtn != null) mouseDpadBtn.setBackground(roundBtnBg(mouseDpadMode));
        if (mouseStatus != null) {
            mouseStatus.setText(mouseDpadMode
                    ? "Modo D-pad: arrasta pra mover o foco, toca pra OK."
                    : "Modo mouse: arrasta o dedo pra mover o cursor.");
        }
    }

    /** Expandir esconde cabeçalho e barra inferior; o botão continua no canto pra voltar. */
    private void toggleMouseExpanded() {
        mouseExpanded = !mouseExpanded;
        applyMouseExpanded();
    }

    private void applyMouseExpanded() {
        boolean hide = mouseExpanded && currentTab == TAB_MOUSE;
        if (headerView != null) headerView.setVisibility(hide ? View.GONE : View.VISIBLE);
        if (bottomNavView != null) bottomNavView.setVisibility(hide ? View.GONE : View.VISIBLE);
        if (mouseExpandBtn != null) mouseExpandBtn.setBackground(roundBtnBg(mouseExpanded));
    }

    private void updateSensLabel(TextView label) {
        label.setText("Velocidade do cursor: "
                + String.format(Locale.US, "%.1fx", mouseSens)
                + (mouseSens < 1.1f ? " (devagar)" : mouseSens > 2.4f ? " (rápida)" : ""));
    }

    /** Área grande do touchpad, com pontinhos e o dedo marcado onde tá tocando. */
    private class TouchpadView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float fingerX = -1, fingerY = -1;
        private boolean active = false, twoFingers = false;

        TouchpadView() { super(MainActivity.this); }

        void setFinger(float x, float y, boolean isActive, boolean two) {
            fingerX = x; fingerY = y; active = isActive; twoFingers = two;
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth(), h = getHeight();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x33FFFFFF);
            int step = dp(30);
            for (int gx = step; gx < w; gx += step) {
                for (int gy = step; gy < h; gy += step) {
                    canvas.drawCircle(gx, gy, dp(2), paint);
                }
            }
            paint.setColor(0x55C4B5FD);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(dp(64));
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            canvas.drawText("↖", w / 2f, h / 2f + dp(22), paint);
            if (active && fingerX >= 0) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(3));
                paint.setColor(twoFingers ? ACCENT2 : ACCENT);
                canvas.drawCircle(fingerX, fingerY, dp(34), paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0x88FFFFFF);
                canvas.drawCircle(fingerX, fingerY, dp(6), paint);
            }
        }
    }

    private boolean onMouseTouch(TouchpadView pad, MotionEvent event) {
        if (mouseDpadMode) return onDpadTouch(pad, event);
        long now = System.currentTimeMillis();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (pad.getParent() != null) {
                    pad.getParent().requestDisallowInterceptTouchEvent(true);
                }
                ensureMouse();
                mouseDownAt = now;
                mouseLastX = event.getX();
                mouseLastY = event.getY();
                mouseMoved = 0;
                mouseTwoFingers = false;
                mouseLongFired = false;
                mouseHandler.removeCallbacks(mouseLongPress);
                mouseHandler.postDelayed(mouseLongPress, 450);
                pad.setFinger(event.getX(), event.getY(), true, false);
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                mouseHandler.removeCallbacks(mouseLongPress);
                if (mouseGestureHeld) {
                    mouseGestureHeld = false;
                    mouseLongFired = false;
                    mouseCommand("U");
                }
                mouseTwoFingers = true;
                mouseTwoDownAt = now;
                mouseTwoMoved = 0;
                mouseCentroidY = centroidY(event);
                pad.setFinger(event.getX(0), event.getY(0), true, true);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (event.getPointerCount() >= 2) {
                    float cy = centroidY(event);
                    float dy = cy - mouseCentroidY;
                    mouseCentroidY = cy;
                    mouseTwoMoved += Math.abs(dy);
                    synchronized (pendingMouseCmds) {
                        pendingWheel += dy * mouseSens / 30.0;
                    }
                    scheduleMouseFlush();
                    pad.setFinger(event.getX(0), event.getY(0), true, true);
                } else {
                    float dx = event.getX() - mouseLastX;
                    float dy = event.getY() - mouseLastY;
                    mouseLastX = event.getX();
                    mouseLastY = event.getY();
                    mouseMoved += Math.abs(dx) + Math.abs(dy);
                    if (mouseMoved > dp(14) && !mouseLongFired) {
                        mouseHandler.removeCallbacks(mouseLongPress);
                    }
                    synchronized (pendingMouseCmds) {
                        pendingDx += dx * mouseSens;
                        pendingDy += dy * mouseSens;
                    }
                    scheduleMouseFlush();
                    pad.setFinger(event.getX(), event.getY(), true, false);
                }
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                if (mouseTwoFingers && now - mouseTwoDownAt < 300 && mouseTwoMoved < dp(16)) {
                    vibrate();
                    mouseCommand("R"); // toque com dois dedos = clique direito
                    mouseTwoFingers = false;
                    mouseDownAt = 0; // o dedo que sobrou não vira clique ao soltar
                }
                // O dedo que fica continua de onde está, sem pular o cursor.
                int remaining = event.getActionIndex() == 0 ? 1 : 0;
                if (remaining < event.getPointerCount()) {
                    mouseLastX = event.getX(remaining);
                    mouseLastY = event.getY(remaining);
                }
                return true;
            case MotionEvent.ACTION_UP:
                mouseHandler.removeCallbacks(mouseLongPress);
                pad.setFinger(-1, -1, false, false);
                if (mouseLongFired) {
                    mouseLongFired = false;
                    mouseGestureHeld = false;
                    mouseCommand("U");
                    setMouseStatusReady();
                } else if (!mouseTwoFingers && mouseDownAt > 0
                        && now - mouseDownAt < 300 && mouseMoved < dp(14)) {
                    vibrateTick();
                    mouseClick();
                }
                mouseTwoFingers = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                mouseHandler.removeCallbacks(mouseLongPress);
                pad.setFinger(-1, -1, false, false);
                if (mouseGestureHeld) {
                    mouseGestureHeld = false;
                    mouseLongFired = false;
                    mouseCommand("U");
                }
                mouseTwoFingers = false;
                return true;
            default:
                return true;
        }
    }

    /** Modo D-pad no touchpad: cada arrasto de ~36dp manda uma seta; toque curto manda OK. */
    private boolean onDpadTouch(TouchpadView pad, MotionEvent event) {
        long now = System.currentTimeMillis();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (pad.getParent() != null) {
                    pad.getParent().requestDisallowInterceptTouchEvent(true);
                }
                mouseDownAt = now;
                mouseLastX = event.getX();
                mouseLastY = event.getY();
                mouseMoved = 0;
                dpadAccX = 0;
                dpadAccY = 0;
                pad.setFinger(event.getX(), event.getY(), true, false);
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = event.getX() - mouseLastX;
                float dy = event.getY() - mouseLastY;
                mouseLastX = event.getX();
                mouseLastY = event.getY();
                mouseMoved += Math.abs(dx) + Math.abs(dy);
                dpadAccX += dx;
                dpadAccY += dy;
                float step = dp(36);
                while (Math.abs(dpadAccX) >= step || Math.abs(dpadAccY) >= step) {
                    if (Math.abs(dpadAccX) >= Math.abs(dpadAccY)) {
                        key(dpadAccX > 0 ? 22 : 21);
                        dpadAccX -= Math.signum(dpadAccX) * step;
                    } else {
                        key(dpadAccY > 0 ? 20 : 19);
                        dpadAccY -= Math.signum(dpadAccY) * step;
                    }
                    vibrateTick();
                }
                pad.setFinger(event.getX(), event.getY(), true, false);
                return true;
            }
            case MotionEvent.ACTION_UP:
                pad.setFinger(-1, -1, false, false);
                if (now - mouseDownAt < 300 && mouseMoved < dp(14)) {
                    vibrateTick();
                    key(23); // OK
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                pad.setFinger(-1, -1, false, false);
                return true;
            default:
                return true;
        }
    }

    private float centroidY(MotionEvent event) {
        float sum = 0;
        for (int i = 0; i < event.getPointerCount(); i++) sum += event.getY(i);
        return sum / event.getPointerCount();
    }

    private void mouseClick() {
        mouseCommand("D");
        mouseCommand("U");
    }

    private void toggleMouseHold() {
        mouseHold = !mouseHold;
        if (mouseHoldBtn != null) mouseHoldBtn.setBackground(roundBtnBg(mouseHold));
        mouseCommand(mouseHold ? "D" : "U");
        if (mouseStatus != null) {
            mouseStatus.setText(mouseHold
                    ? "Clique segurado — arrasta pra mover, toca na mãozinha de novo pra soltar."
                    : "Clique solto.");
        }
    }

    private void releaseMouseButtons() {
        mouseHandler.removeCallbacks(mouseLongPress);
        if (mouseHold || mouseGestureHeld) {
            mouseHold = false;
            mouseGestureHeld = false;
            mouseLongFired = false;
            if (mouseHoldBtn != null) mouseHoldBtn.setBackground(roundBtnBg(false));
            mouseCommand("U");
        }
    }

    private void resetMouse() {
        mouseStream = null;
        mouseMode = 0;
        mouseStarting = false;
        mouseHold = false;
        mouseGestureHeld = false;
        mouseLongFired = false;
        synchronized (pendingMouseCmds) {
            pendingDx = pendingDy = pendingWheel = 0;
            pendingMouseCmds.clear();
        }
        if (adbMouse != null) adbMouse.close();
        if (mouseHoldBtn != null) mouseHoldBtn.setBackground(roundBtnBg(false));
        if (mouseStatus != null) {
            mouseStatus.setText("Preparando o mouse no aparelho...");
        }
    }

    private void setMouseStatusReady() {
        if (mouseStatus == null) return;
        if (!adb.connected || connectedIp.isEmpty()) {
            mouseStatus.setText("Conecta num aparelho primeiro — ele é achado sozinho na rede, ou digita o IP na aba Mais.");
        } else if (mouseMode == 1) {
            mouseStatus.setText("Cursor ativado no aparelho — arrasta o dedo aqui pra mover.");
        } else if (mouseMode == 2) {
            mouseStatus.setText("Neste aparelho o desenho do cursor pode não aparecer, "
                    + "mas arrastar e tocar clica onde tu apontar.");
        } else {
            mouseStatus.setText("Conectado — arrasta o dedo no touchpad pra mover o cursor.");
        }
    }

    /** Sobe o ajudante do mouse no aparelho (uma vez por conexão). */
    private void ensureMouse() {
        AdbClient.RawStream rs = mouseStream;
        if (rs != null && !rs.closed) return;
        if (rs != null) { mouseStream = null; mouseMode = 0; }
        if (!adb.connected || connectedIp.isEmpty()) {
            if (mouseStatus != null) {
                mouseStatus.setText("Conecta num aparelho primeiro — ele é achado sozinho "
                        + "na rede, ou digita o IP na aba Mais.");
            }
            return;
        }
        if (mouseStarting) return;
        mouseStarting = true;
        if (mouseStatus != null) mouseStatus.setText("Preparando o mouse no aparelho...");
        final String ip = connectedIp;
        io.execute(() -> {
            try {
                int screenW = 1920, screenH = 1080;
                try {
                    String wm = adb.shell("wm size");
                    Matcher m = Pattern.compile("(\\d+)x(\\d+)").matcher(wm);
                    while (m.find()) { // o último é o tamanho valendo (override)
                        screenW = Integer.parseInt(m.group(1));
                        screenH = Integer.parseInt(m.group(2));
                    }
                } catch (Exception ignored) {}
                String have = adb.shell("ls -l /data/local/tmp/mouse.jar 2>/dev/null").trim();
                if (!have.contains(" " + MouseJar.SIZE + " ")) {
                    adb.shell("echo " + MouseJar.B64 + " | base64 -d > /data/local/tmp/mouse.jar");
                }
                adbMouse.connect(ip, 5555);
                AdbClient.RawStream stream = adbMouse.openRaw(
                        "shell:app_process -cp /data/local/tmp/mouse.jar / MouseHelper");
                mouseStream = stream;
                stream.setLineListener(line -> ui.post(() -> onMouseHelperLine(line)));
                writeMouseRaw("S " + screenW + " " + screenH);
                flushMouse();
                List<String> queued;
                synchronized (pendingMouseCmds) {
                    queued = new ArrayList<>(pendingMouseCmds);
                    pendingMouseCmds.clear();
                }
                for (String cmd : queued) writeMouseRaw(cmd);
            } catch (Exception e) {
                mouseStream = null;
                mouseMode = 0;
                ui.post(() -> {
                    if (mouseStatus != null) {
                        mouseStatus.setText("Não consegui preparar o mouse neste aparelho. "
                                + "Confere a conexão e tenta de novo tocando no touchpad.");
                    }
                });
            } finally {
                mouseStarting = false;
            }
        });
    }

    private void onMouseHelperLine(String line) {
        if (line.startsWith("UHID-OK")) {
            mouseMode = 1;
            if (mouseStatus != null) {
                mouseStatus.setText("Mouse criado no aparelho — arrasta o dedo e vê o cursor se mexer.");
            }
            // Confirma de verdade: o mouse virtual tem que aparecer na lista
            // de dispositivos de entrada do aparelho.
            io.execute(() -> {
                try {
                    Thread.sleep(600);
                    String devs = adb.shell("cat /proc/bus/input/devices");
                    boolean seen = devs.contains("LilMouse");
                    ui.post(() -> {
                        if (mouseStatus == null || mouseMode != 1) return;
                        mouseStatus.setText(seen
                                ? "Cursor ativado no aparelho — arrasta o dedo aqui pra mover."
                                : "O aparelho aceitou o mouse, mas não confirmei o cursor. "
                                        + "Arrasta o dedo e vê se ele se mexe na tela.");
                    });
                } catch (Exception ignored) {}
            });
        } else if (line.startsWith("INJECT-OK")) {
            mouseMode = 2;
            setMouseStatusReady();
        } else if (line.startsWith("ERRO")) {
            mouseMode = 0;
            if (mouseStatus != null) {
                mouseStatus.setText("O mouse não funcionou neste aparelho. "
                        + "Usa a aba Controle por enquanto.");
            }
        }
    }

    /** Junta os movimentos do dedo e manda em pacotes, sem travar a tela. */
    private void scheduleMouseFlush() {
        synchronized (pendingMouseCmds) {
            if (mouseFlushScheduled) return;
            mouseFlushScheduled = true;
        }
        mouseHandler.postDelayed(() -> {
            synchronized (pendingMouseCmds) { mouseFlushScheduled = false; }
            flushMouse();
        }, 12);
    }

    private void flushMouse() {
        AdbClient.RawStream rs = mouseStream;
        if (rs == null || rs.closed) return; // guarda o movimento até o mouse subir
        int dx, dy, wheel;
        synchronized (pendingMouseCmds) {
            dx = (int) pendingDx;
            dy = (int) pendingDy;
            wheel = (int) pendingWheel;
            pendingDx -= dx;
            pendingDy -= dy;
            pendingWheel -= wheel;
        }
        if (dx != 0 || dy != 0) writeMouseRaw("M " + dx + " " + dy);
        if (wheel != 0) writeMouseRaw("W " + wheel);
    }

    /** Comando de botão (D/U/R): sai depois do movimento já acumulado. */
    private void mouseCommand(String cmd) {
        flushMouse();
        AdbClient.RawStream rs = mouseStream;
        if (rs == null || rs.closed) {
            synchronized (pendingMouseCmds) {
                if (pendingMouseCmds.size() < 20) pendingMouseCmds.add(cmd);
            }
            ensureMouse();
            return;
        }
        writeMouseRaw(cmd);
    }

    private void writeMouseRaw(final String cmd) {
        mouseIo.execute(() -> {
            AdbClient.RawStream rs = mouseStream;
            if (rs == null) return;
            try {
                rs.write((cmd + "\n").getBytes("UTF-8"));
            } catch (Exception e) {
                mouseStream = null;
                mouseMode = 0;
                ui.post(() -> {
                    if (mouseStatus != null && currentTab == TAB_MOUSE) {
                        mouseStatus.setText("A conexão do mouse caiu. Toca no touchpad pra tentar de novo.");
                    }
                });
            }
        });
    }

    private LinearLayout buildMidiaTab() {
        LinearLayout page = tabInner();

        LinearLayout cover = new LinearLayout(this);
        cover.setOrientation(LinearLayout.VERTICAL);
        cover.setGravity(Gravity.CENTER);
        cover.setBackground(gradient(0xFF3B2166, 0xFF14101F, 26));
        cover.setElevation(dp(8));
        cover.setPadding(dp(20), dp(26), dp(20), dp(26));
        LinearLayout.LayoutParams coverLp = new LinearLayout.LayoutParams(-1, dp(196));
        coverLp.topMargin = dp(4);
        cover.setLayoutParams(coverLp);
        TextView coverIcon = text("♫", 44, 0xFFE9D5FF, true);
        coverIcon.setGravity(Gravity.CENTER);
        cover.addView(coverIcon);
        mediaTitle2 = text("Nada tocando", 20, TEXT, true);
        mediaTitle2.setGravity(Gravity.CENTER);
        mediaTitle2.setMaxLines(2);
        mediaTitle2.setEllipsize(TextUtils.TruncateAt.END);
        cover.addView(mediaTitle2);
        mediaPos2 = text("", 14, 0xFFCDBCF5, false);
        mediaPos2.setGravity(Gravity.CENTER);
        cover.addView(mediaPos2);
        page.addView(cover);

        LinearLayout controls = card();
        LinearLayout row1 = row();
        row1.setGravity(Gravity.CENTER_VERTICAL);
        row1.addView(mediaBtn("⏮", 88, 60));
        row1.addView(mediaBtn("-10s", 89, 60));
        playPauseBtn2 = mediaBtn("▶", 85, 72);
        playPauseBtn2.setBackground(gradient(ACCENT, ACCENT2, 999));
        playPauseBtn2.setTextSize(24);
        LinearLayout.LayoutParams playLp = new LinearLayout.LayoutParams(dp(76), dp(76));
        playLp.setMargins(dp(5), dp(4), dp(5), dp(4));
        playPauseBtn2.setLayoutParams(playLp);
        row1.addView(playPauseBtn2);
        row1.addView(mediaBtn("+10s", 90, 60));
        row1.addView(mediaBtn("⏭", 87, 60));
        controls.addView(row1);

        LinearLayout row2 = row();
        row2.setGravity(Gravity.CENTER);
        Button minus5 = actionButton("-5s", BTN);
        press(minus5, () -> seekSeconds(-5), false);
        row2.addView(minus5, weightedBtn());
        Button stop = actionButton("⏹ Parar", BTN);
        press(stop, () -> key(86), false);
        row2.addView(stop, weightedBtn());
        Button plus5 = actionButton("+5s", BTN);
        press(plus5, () -> seekSeconds(5), false);
        row2.addView(plus5, weightedBtn());
        controls.addView(row2);
        page.addView(controls);

        LinearLayout volume = card();
        volume.addView(sectionTitle("Volume"));
        volume.addView(buttonRow(new String[]{"Vol −", "Mudo", "Vol +"}, new int[]{25, 164, 24}));
        page.addView(volume);
        return page;
    }

    private LinearLayout buildTecladoTab() {
        LinearLayout page = tabInner();

        LinearLayout kb = card();
        kb.addView(sectionTitle("Digitar no projetor"));
        kb.addView(text("O texto vai para o campo focado na tela do projetor — busca, login, o que estiver aberto.", 13, MUTED, false));
        textField = new EditText(this);
        textField.setHint("Digite aqui...");
        textField.setTextColor(TEXT);
        textField.setHintTextColor(MUTED);
        textField.setTextSize(17);
        textField.setBackground(roundStroke(BTN, 16, BORDER));
        textField.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams fieldLp = new LinearLayout.LayoutParams(-1, -2);
        fieldLp.topMargin = dp(8);
        fieldLp.bottomMargin = dp(8);
        kb.addView(textField, fieldLp);

        LinearLayout kbRow = row();
        Button send = actionButton("Enviar texto", ACCENT);
        send.setBackground(gradient(ACCENT, ACCENT2, 14));
        send.setTypeface(Typeface.DEFAULT_BOLD);
        press(send, () -> sendText(), false);
        kbRow.addView(send, weightedBtn());
        Button del = actionButton("⌫ Apagar", BTN);
        press(del, () -> key(67), true);
        kbRow.addView(del, weightedBtn());
        Button enter = actionButton("Enter", BTN);
        press(enter, () -> key(66), false);
        kbRow.addView(enter, weightedBtn());
        kb.addView(kbRow);
        page.addView(kb);

        LinearLayout nums = card();
        nums.addView(sectionTitle("Números"));
        nums.addView(buttonRow(new String[]{"1", "2", "3"}, new int[]{8, 9, 10}));
        nums.addView(buttonRow(new String[]{"4", "5", "6"}, new int[]{11, 12, 13}));
        nums.addView(buttonRow(new String[]{"7", "8", "9"}, new int[]{14, 15, 16}));
        nums.addView(buttonRow(new String[]{"", "0", ""}, new int[]{-1, 7, -1}));
        page.addView(nums);
        return page;
    }

    private LinearLayout buildAppsTab() {
        LinearLayout page = tabInner();

        LinearLayout head = card();
        LinearLayout headRow = row();
        headRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = sectionTitle("Apps do aparelho");
        title.setPadding(0, 0, 0, 0);
        headRow.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        appsRefreshBtn = actionButton("Atualizar", BTN);
        tap(appsRefreshBtn, () -> ensureAppsLoaded(true));
        LinearLayout.LayoutParams refreshLp = new LinearLayout.LayoutParams(dp(104), dp(42));
        headRow.addView(appsRefreshBtn, refreshLp);
        head.addView(headRow);
        appsStatus = text("Conecta num aparelho pra ver os apps dele aqui.", 13, MUTED, false);
        head.addView(appsStatus);
        appsSearch = new EditText(this);
        appsSearch.setHint("Buscar app...");
        appsSearch.setTextColor(TEXT);
        appsSearch.setHintTextColor(MUTED);
        appsSearch.setTextSize(15);
        appsSearch.setSingleLine(true);
        appsSearch.setBackground(roundStroke(BTN, 16, BORDER));
        appsSearch.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(-1, -2);
        searchLp.topMargin = dp(8);
        head.addView(appsSearch, searchLp);
        appsSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) {}
            @Override public void onTextChanged(CharSequence c, int a, int b, int d) { renderApps(); }
            @Override public void afterTextChanged(Editable e) {}
        });
        page.addView(head);

        appsGrid = new LinearLayout(this);
        appsGrid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams gridLp = new LinearLayout.LayoutParams(-1, -2);
        gridLp.topMargin = dp(12);
        page.addView(appsGrid, gridLp);
        return page;
    }

    private LinearLayout buildEnviarTab() {
        LinearLayout page = tabInner();

        LinearLayout head = card();
        head.addView(sectionTitle("Enviar arquivos pro aparelho"));
        head.addView(text("Igual ao Files Transfer to TV, mas sem instalar nada no projetor: "
                + "escolhe os arquivos aqui e eles vão direto pela rede Wi-Fi, em alta "
                + "velocidade, pra pasta Download/LilController do aparelho. APK pode "
                + "instalar sozinho ao terminar.", 13, MUTED, false));
        sendDest = text("Destino: nenhum aparelho conectado ainda.", 13, AMBER, true);
        sendDest.setPadding(0, dp(8), 0, 0);
        head.addView(sendDest);
        Button pick = actionButton("Escolher arquivos", ACCENT);
        pick.setBackground(gradient(ACCENT, ACCENT2, 14));
        pick.setTypeface(Typeface.DEFAULT_BOLD);
        tap(pick, () -> pickFiles());
        LinearLayout.LayoutParams pickLp = new LinearLayout.LayoutParams(-1, dp(54));
        pickLp.topMargin = dp(10);
        head.addView(pick, pickLp);
        head.addView(text("Também dá pra mandar de outro app: Compartilhar → Lil Controller.", 12, MUTED, false));
        page.addView(head);

        LinearLayout queue = card();
        queue.addView(sectionTitle("Na fila"));
        sendList = new LinearLayout(this);
        sendList.setOrientation(LinearLayout.VERTICAL);
        queue.addView(sendList);
        installApkCheck = new CheckBox(this);
        installApkCheck.setText("Instalar APK no aparelho depois de enviar");
        installApkCheck.setTextColor(TEXT);
        installApkCheck.setTextSize(14);
        installApkCheck.setChecked(true);
        installApkCheck.setButtonTintList(ColorStateList.valueOf(ACCENT));
        LinearLayout.LayoutParams checkLp = new LinearLayout.LayoutParams(-1, -2);
        checkLp.topMargin = dp(8);
        queue.addView(installApkCheck, checkLp);
        page.addView(queue);

        LinearLayout sendCard = card();
        sendBtn = actionButton("Enviar agora", ACCENT);
        sendBtn.setBackground(gradient(ACCENT, ACCENT2, 14));
        sendBtn.setTypeface(Typeface.DEFAULT_BOLD);
        tap(sendBtn, () -> sendFiles());
        sendCard.addView(sendBtn, new LinearLayout.LayoutParams(-1, dp(56)));
        cancelSendBtn = actionButton("Cancelar envio", BTN);
        tap(cancelSendBtn, () -> {
            sendCancelled = true;
            FileSender fs = currentSender;
            if (fs != null) fs.cancel();
            if (sendStatus != null) sendStatus.setText("Cancelando...");
        });
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(-1, dp(48));
        cancelLp.topMargin = dp(8);
        cancelSendBtn.setLayoutParams(cancelLp);
        cancelSendBtn.setVisibility(View.GONE);
        sendCard.addView(cancelSendBtn);
        sendProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        sendProgress.setMax(1000);
        sendProgress.setProgress(0);
        sendProgress.setProgressTintList(ColorStateList.valueOf(ACCENT));
        sendProgress.setProgressBackgroundTintList(ColorStateList.valueOf(BTN));
        LinearLayout.LayoutParams progLp = new LinearLayout.LayoutParams(-1, dp(10));
        progLp.topMargin = dp(12);
        sendCard.addView(sendProgress, progLp);
        sendStatus = text("Escolhe os arquivos e toca em Enviar agora.", 13, MUTED, false);
        sendStatus.setPadding(0, dp(8), 0, 0);
        sendCard.addView(sendStatus);
        sendLog = text("", 13, MUTED, false);
        sendCard.addView(sendLog);
        page.addView(sendCard);

        renderSendItems();
        return page;
    }

    private void renderSendItems() {
        if (sendList == null) return;
        sendList.removeAllViews();
        if (sendItems.isEmpty()) {
            sendList.addView(text("Nenhum arquivo escolhido ainda.", 13, MUTED, false));
            return;
        }
        long total = 0;
        for (final SendItem item : new ArrayList<>(sendItems)) {
            total += Math.max(0, item.size);
            LinearLayout rowItem = row();
            rowItem.setGravity(Gravity.CENTER_VERTICAL);
            rowItem.setBackground(roundStroke(BTN, 14, BORDER));
            rowItem.setPadding(dp(12), dp(8), dp(8), dp(8));
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            TextView name = text(item.name, 14, TEXT, true);
            name.setSingleLine(true);
            name.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            texts.addView(name);
            texts.addView(text(item.size >= 0 ? fmtBytes(item.size) : "tamanho desconhecido", 12, MUTED, false));
            rowItem.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
            Button remove = actionButton("✕", BTN);
            remove.setTextSize(14);
            tap(remove, () -> {
                if (sending) { toast("Espera o envio terminar"); return; }
                sendItems.remove(item);
                renderSendItems();
            });
            rowItem.addView(remove, new LinearLayout.LayoutParams(dp(44), dp(44)));
            LinearLayout.LayoutParams itemLp = new LinearLayout.LayoutParams(-1, -2);
            itemLp.setMargins(0, dp(4), 0, dp(4));
            sendList.addView(rowItem, itemLp);
        }
        TextView totalText = text(sendItems.size() + (sendItems.size() == 1 ? " arquivo · " : " arquivos · ")
                + fmtBytes(total) + " no total", 13, MUTED, true);
        totalText.setPadding(0, dp(8), 0, 0);
        sendList.addView(totalText);
    }

    private void pickFiles() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQ_PICK_FILES);
        } catch (Exception e) {
            toast("Não achei um seletor de arquivos neste celular");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK_FILES || resultCode != RESULT_OK || data == null) return;
        int added = 0;
        if (data.getClipData() != null) {
            for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                if (addSendUri(data.getClipData().getItemAt(i).getUri())) added++;
            }
        } else if (data.getData() != null) {
            if (addSendUri(data.getData())) added++;
        }
        if (added > 0) {
            renderSendItems();
            selectTab(TAB_ENVIAR);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleShareIntent(intent);
    }

    /** Compartilhar de outro app (arquivo/APK) cai direto na fila da aba Enviar. */
    private void handleShareIntent(Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        int added = 0;
        try {
            if (Intent.ACTION_SEND.equals(action)) {
                Uri uri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
                if (uri != null && addSendUri(uri)) added++;
            } else if (Intent.ACTION_SEND_MULTIPLE.equals(action)) {
                ArrayList<Uri> uris = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
                if (uris != null) for (Uri uri : uris) if (addSendUri(uri)) added++;
            }
        } catch (Exception ignored) {}
        if (added > 0) {
            renderSendItems();
            selectTab(TAB_ENVIAR);
            toast(added == 1 ? "Arquivo na fila — toca em Enviar agora"
                    : added + " arquivos na fila — toca em Enviar agora");
        }
    }

    private boolean addSendUri(Uri uri) {
        if (uri == null) return false;
        try {
            getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {}
        String name = null;
        long size = -1;
        Cursor c = null;
        try {
            c = getContentResolver().query(uri,
                    new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}, null, null, null);
            if (c != null && c.moveToFirst()) {
                int ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int si = c.getColumnIndex(OpenableColumns.SIZE);
                if (ni >= 0 && !c.isNull(ni)) name = c.getString(ni);
                if (si >= 0 && !c.isNull(si)) size = c.getLong(si);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        if (name == null || name.trim().isEmpty()) {
            String seg = uri.getLastPathSegment();
            name = seg == null ? "arquivo" : seg.substring(seg.lastIndexOf('/') + 1);
        }
        if (size < 0) {
            try {
                ParcelFileDescriptor pfd = getContentResolver().openFileDescriptor(uri, "r");
                if (pfd != null) { size = pfd.getStatSize(); pfd.close(); }
            } catch (Exception ignored) {}
        }
        for (SendItem existing : sendItems) {
            if (existing.uri.equals(uri)) return false;
        }
        sendItems.add(new SendItem(uri, name.trim(), size));
        return true;
    }

    private FileSender.ChunkSource chunkSource(final Uri uri) {
        return offset -> {
            try {
                final ParcelFileDescriptor pfd = getContentResolver().openFileDescriptor(uri, "r");
                if (pfd != null) {
                    FileInputStream in = new FileInputStream(pfd.getFileDescriptor());
                    in.getChannel().position(offset);
                    return new FilterInputStream(in) {
                        @Override public void close() throws IOException {
                            try { super.close(); } finally { pfd.close(); }
                        }
                    };
                }
            } catch (Exception ignored) {}
            InputStream in = getContentResolver().openInputStream(uri);
            if (in == null) throw new IOException("não consegui abrir o arquivo");
            long left = offset;
            while (left > 0) {
                long skipped = in.skip(left);
                if (skipped <= 0) {
                    if (in.read() < 0) break;
                    skipped = 1;
                }
                left -= skipped;
            }
            return in;
        };
    }

    private void updateSendDest() {
        if (sendDest == null) return;
        if (adb.connected && !connectedIp.isEmpty()) {
            sendDest.setText("Destino: " + (connectedModel.isEmpty() ? "aparelho" : connectedModel)
                    + " · " + connectedIp + " → Download/LilController");
            sendDest.setTextColor(GREEN);
        } else {
            sendDest.setText("Destino: nenhum aparelho conectado ainda — ele é achado sozinho na rede, ou digita o IP na aba Mais.");
            sendDest.setTextColor(AMBER);
        }
    }

    private void sendFiles() {
        if (sending) return;
        if (!adb.connected || connectedIp.isEmpty()) {
            toast("Conecta num aparelho primeiro");
            selectTab(TAB_MAIS);
            return;
        }
        if (sendItems.isEmpty()) { toast("Escolhe pelo menos um arquivo"); return; }
        for (SendItem item : sendItems) {
            if (item.size < 0) { toast("Não consegui saber o tamanho de " + item.name); return; }
        }
        final List<SendItem> queue = new ArrayList<>(sendItems);
        final String ip = connectedIp;
        final boolean installApk = installApkCheck != null && installApkCheck.isChecked();
        sending = true;
        sendCancelled = false;
        sendBtn.setText("Enviando...");
        cancelSendBtn.setVisibility(View.VISIBLE);
        sendProgress.setProgress(0);
        sendLog.setText("");
        polling = false; // libera o canal ADB pra subir o receptor e instalar
        io.execute(() -> {
            PowerManager.WakeLock wake = null;
            WifiManager.WifiLock wifiLock = null;
            try {
                try {
                    PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
                    wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "lilcontroller:enviar");
                    wake.acquire(30 * 60 * 1000L);
                    WifiManager wm = (WifiManager) getApplicationContext()
                            .getSystemService(Context.WIFI_SERVICE);
                    if (wm != null) {
                        wifiLock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "lilcontroller:enviar");
                        wifiLock.acquire();
                    }
                } catch (Exception ignored) {}

                String token = randomToken();
                ui.post(() -> sendStatus.setText("Preparando o aparelho pra receber..."));
                startReceiver(token);

                long totalAll = 0;
                for (SendItem item : queue) totalAll += Math.max(0, item.size);
                final long totalBytes = totalAll;
                long baseSent = 0;
                for (final SendItem item : queue) {
                    if (sendCancelled) throw new IOException("cancelado");
                    final long base = baseSent;
                    ui.post(() -> sendStatus.setText("Preparando " + item.name + "..."));
                    FileSender.ChunkSource source = chunkSource(item.uri);
                    String md5 = FileSender.md5Hex(source);
                    final long startMs = System.currentTimeMillis();
                    final long[] lastUi = {0};
                    FileSender sender = new FileSender(ip, token);
                    currentSender = sender;
                    String path = sender.send(item.name, Math.max(0, item.size), md5, source,
                            (sent, total) -> {
                                long now = System.currentTimeMillis();
                                if (now - lastUi[0] < 250 && sent < total) return;
                                lastUi[0] = now;
                                double secs = Math.max(0.1, (now - startMs) / 1000.0);
                                double speed = sent / secs;
                                long eta = speed > 0 ? (long) ((total - sent) / speed) : 0;
                                int pct = totalBytes > 0
                                        ? (int) ((base + sent) * 1000 / totalBytes) : 0;
                                ui.post(() -> {
                                    sendProgress.setProgress(pct);
                                    sendStatus.setText("Enviando " + item.name + " · "
                                            + (total > 0 ? (sent * 100 / total) : 100) + "% · "
                                            + fmtBytes(sent) + " de " + fmtBytes(total) + " · "
                                            + fmtBytes((long) speed) + "/s"
                                            + (eta > 0 ? " · faltam ~" + eta + "s" : ""));
                                });
                            });
                    currentSender = null;
                    baseSent += Math.max(0, item.size);
                    ui.post(() -> {
                        sendItems.remove(item);
                        renderSendItems();
                        appendSendLog("✓ " + item.name + " → " + path);
                    });
                    if (installApk && item.name.toLowerCase(Locale.US).endsWith(".apk")) {
                        ui.post(() -> sendStatus.setText("Instalando " + item.name + " no aparelho..."));
                        String out = adb.shell("pm install -r '" + path.replace("'", "'\\''") + "' 2>&1", 180000);
                        if (out.contains("Success")) {
                            ui.post(() -> appendSendLog("✓ " + item.name + " instalado no aparelho"));
                        } else {
                            final String detail = out.trim();
                            ui.post(() -> appendSendLog("✕ Não instalou " + item.name
                                    + (detail.isEmpty() ? "" : ": " + detail)));
                        }
                    }
                }
                ui.post(() -> {
                    sendProgress.setProgress(1000);
                    sendStatus.setText("Pronto! Arquivo(s) no aparelho, em Download/LilController.");
                });
            } catch (Exception e) {
                final String msg = e.getMessage() == null ? "erro desconhecido" : e.getMessage();
                ui.post(() -> sendStatus.setText("cancelado".equals(msg)
                        ? "Envio cancelado." : "Não deu pra enviar: " + msg));
            } finally {
                currentSender = null;
                sending = false;
                try { if (wake != null && wake.isHeld()) wake.release(); } catch (Exception ignored) {}
                try { if (wifiLock != null && wifiLock.isHeld()) wifiLock.release(); } catch (Exception ignored) {}
                ui.post(() -> {
                    sendBtn.setText("Enviar agora");
                    cancelSendBtn.setVisibility(View.GONE);
                });
                if (adb.connected) startPolling();
            }
        });
    }

    private void appendSendLog(String line) {
        if (sendLog == null) return;
        String current = sendLog.getText().toString();
        sendLog.setText(current.isEmpty() ? line : current + "\n" + line);
    }

    /**
     * Sobe o receptor no aparelho pelo ADB (só 5 KB, uma vez) e deixa ele
     * escutando na porta do FileSender. Os bytes do arquivo NÃO passam
     * pelo ADB — vão direto do celular pro aparelho pela rede.
     */
    private void startReceiver(String token) throws Exception {
        String have = adb.shell("md5sum /data/local/tmp/lilrecv.jar 2>/dev/null");
        if (!have.contains(RecvJar.MD5)) {
            adb.shell("echo " + RecvJar.B64 + " | base64 -d > /data/local/tmp/lilrecv.jar");
        }
        adb.shell("kill $(cat /data/local/tmp/lilrecv.pid 2>/dev/null) 2>/dev/null; sleep 1; "
                + "rm -f /data/local/tmp/lilrecv.log; "
                + "nohup app_process -cp /data/local/tmp/lilrecv.jar / Recv " + token + " "
                + FileSender.PORT + " /sdcard/Download/LilController "
                + "> /data/local/tmp/lilrecv.log 2>&1 & echo $! > /data/local/tmp/lilrecv.pid");
        long deadline = System.currentTimeMillis() + 10000;
        while (System.currentTimeMillis() < deadline) {
            String log = adb.shell("cat /data/local/tmp/lilrecv.log 2>/dev/null");
            if (log.contains("READY")) return;
            Thread.sleep(300);
        }
        throw new IOException("o aparelho não abriu a porta de recebimento — confere se ele tá ligado e na mesma rede Wi-Fi");
    }

    private static String randomToken() {
        byte[] bytes = new byte[12];
        new SecureRandom().nextBytes(bytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format(Locale.US, "%02x", b & 0xff));
        return sb.toString();
    }

    private static String fmtBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.0f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024) return String.format(Locale.US, "%.1f MB", bytes / 1048576.0);
        return String.format(Locale.US, "%.2f GB", bytes / 1073741824.0);
    }


    private LinearLayout buildMaisTab(String ip) {
        LinearLayout page = tabInner();

        // Enviar e Teclado saíram da barra inferior (que ficou com 5 itens grandes)
        // e moram aqui, em cartões grandes e fáceis de achar.
        LinearLayout more = card();
        more.addView(sectionTitle("Mais opções"));
        LinearLayout moreRow = row();
        Button sendFiles = actionButton("⇪\nEnviar arquivos", BTN);
        sendFiles.setSingleLine(false);
        sendFiles.setTextSize(16);
        sendFiles.setTypeface(Typeface.DEFAULT_BOLD);
        tap(sendFiles, () -> selectTab(TAB_ENVIAR));
        LinearLayout.LayoutParams sendLp = weightedBtn();
        sendLp.height = dp(84);
        moreRow.addView(sendFiles, sendLp);
        Button keyboard = actionButton("⌨\nTeclado", BTN);
        keyboard.setSingleLine(false);
        keyboard.setTextSize(16);
        keyboard.setTypeface(Typeface.DEFAULT_BOLD);
        tap(keyboard, () -> selectTab(TAB_TECLADO));
        LinearLayout.LayoutParams kbLp = weightedBtn();
        kbLp.height = dp(84);
        moreRow.addView(keyboard, kbLp);
        more.addView(moreRow);
        page.addView(more);

        LinearLayout conn = card();
        conn.addView(sectionTitle("Conexão"));
        conn.addView(text("O app procura sozinho os aparelhos na mesma rede Wi-Fi e conecta. Se achar mais de um, toca no que tu quer controlar.", 13, MUTED, false));
        devicesList = new LinearLayout(this);
        devicesList.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams devicesLp = new LinearLayout.LayoutParams(-1, -2);
        devicesLp.topMargin = dp(8);
        conn.addView(devicesList, devicesLp);
        discoveryStatus = text("", 13, MUTED, false);
        conn.addView(discoveryStatus);
        scanBtn = actionButton("Procurar aparelhos na rede", BTN);
        tap(scanBtn, () -> startDiscovery(false));
        LinearLayout.LayoutParams scanLp = new LinearLayout.LayoutParams(-1, dp(50));
        scanLp.topMargin = dp(8);
        conn.addView(scanBtn, scanLp);

        TextView orText = text("Ou digita o IP do aparelho:", 13, MUTED, false);
        orText.setPadding(0, dp(14), 0, 0);
        conn.addView(orText);
        ipField = new EditText(this);
        ipField.setText(ip);
        ipField.setTextColor(TEXT);
        ipField.setHintTextColor(MUTED);
        ipField.setHint("Ex.: 192.168.1.10");
        ipField.setTextSize(16);
        ipField.setBackground(roundStroke(BTN, 16, BORDER));
        ipField.setPadding(dp(16), dp(13), dp(16), dp(13));
        LinearLayout.LayoutParams ipLp = new LinearLayout.LayoutParams(-1, -2);
        ipLp.topMargin = dp(8);
        ipLp.bottomMargin = dp(8);
        conn.addView(ipField, ipLp);
        Button connectBtn = actionButton("Conectar", ACCENT);
        connectBtn.setBackground(gradient(ACCENT, ACCENT2, 14));
        connectBtn.setTypeface(Typeface.DEFAULT_BOLD);
        tap(connectBtn, () -> connect());
        conn.addView(connectBtn, new LinearLayout.LayoutParams(-1, dp(54)));
        statusDetail = text("Desconectado", 13, MUTED, false);
        statusDetail.setPadding(0, dp(10), 0, 0);
        conn.addView(statusDetail);
        page.addView(conn);
        return page;
    }

    private View buildBottomNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackground(roundStroke(CARD, 26, BORDER));
        nav.setElevation(dp(10));
        nav.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams navLp = new LinearLayout.LayoutParams(-1, -2);
        navLp.topMargin = dp(10);
        nav.setLayoutParams(navLp);

        // Só 5 itens, grandes e com respiro. Enviar/Teclado ficam na aba Mais.
        int[] tabs = {0, TAB_MOUSE, 2, TAB_APPS, TAB_MAIS};
        String[] icons = {"✦", "↖", "♫", "▦", "•••"};
        String[] labels = {"Controle", "Mouse", "Mídia", "Apps", "Mais"};
        for (int i = 0; i < labels.length; i++) {
            final int index = tabs[i];
            LinearLayout tab = new LinearLayout(this);
            tab.setOrientation(LinearLayout.VERTICAL);
            tab.setGravity(Gravity.CENTER);
            tab.setMinimumHeight(dp(68));
            tab.setPadding(dp(2), dp(8), dp(2), dp(8));
            tab.setContentDescription(labels[i]);
            TextView icon = text(icons[i], 25, MUTED, true);
            icon.setGravity(Gravity.CENTER);
            icon.setPadding(0, 0, 0, 0);
            tab.addView(icon);
            TextView label = text(labels[i], 13, MUTED, true);
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, dp(3), 0, dp(5));
            tab.addView(label);
            View indicator = new View(this);
            indicator.setBackground(round(ACCENT, 999));
            tab.addView(indicator, new LinearLayout.LayoutParams(dp(30), dp(4)));
            tab.setOnClickListener(v -> selectTab(index));
            nav.addView(tab, new LinearLayout.LayoutParams(0, -2, 1f));
            navTabIndices.add(index);
            tabButtons.add(tab);
            tabIcons.add(icon);
            tabLabels.add(label);
            tabIndicators.add(indicator);
        }
        return nav;
    }

    private void selectTab(int index) {
        currentTab = index;
        for (int i = 0; i < tabPages.size(); i++) {
            tabPages.get(i).setVisibility(i == index ? View.VISIBLE : View.GONE);
        }
        // Enviar/Teclado moram no Mais: é ele que acende na barra.
        int navActive = (index == TAB_ENVIAR || index == TAB_TECLADO) ? TAB_MAIS : index;
        for (int i = 0; i < tabButtons.size(); i++) {
            boolean active = navTabIndices.get(i) == navActive;
            tabButtons.get(i).setBackground(active ? roundStroke(0xFF2A2140, 20, 0xFF4C3A75) : null);
            tabIcons.get(i).setTextColor(active ? 0xFFC4B5FD : MUTED);
            tabLabels.get(i).setTextColor(active ? TEXT : MUTED);
            tabIndicators.get(i).setVisibility(active ? View.VISIBLE : View.INVISIBLE);
        }
        applyMouseExpanded(); // fora da aba Mouse, cabeçalho e barra sempre voltam
        vibrate();
        if (index == TAB_MOUSE) ensureMouse();
        else releaseMouseButtons();
        if (index == TAB_APPS) ensureAppsLoaded(false);
        if (index == TAB_ENVIAR) updateSendDest();
    }

    @Override
    protected void onDestroy() {
        polling = false;
        rawStream = null;
        mouseStream = null;
        adb.close();
        adbRaw.close();
        adbMouse.close();
        super.onDestroy();
    }

    private void connect() {
        String ip = ipField.getText().toString().trim();
        if (ip.isEmpty()) { setStatus("Digite o IP do aparelho na aba Mais."); return; }
        connectTo(ip);
    }

    private void connectTo(final String ip) {
        if (ipField != null) ipField.setText(ip);
        getSharedPreferences("remote", MODE_PRIVATE).edit().putString("ip", ip).apply();
        setStatus("Conectando...", "Conectando em " + ip + "...");
        polling = false;
        rawStream = null;
        resetMouse();
        adb.close();
        adbRaw.close();
        io.execute(() -> {
            try {
                adb.connect(ip, 5555);
                String[] props = adb.shell("getprop ro.product.model; getprop persist.sys.locale").trim().split("\n");
                String model = props.length > 0 ? props[0].trim() : "Aparelho";
                connectedModel = model;
                connectedIp = ip;
                connectedLocale = props.length > 1 ? props[1].trim() : "";
                getSharedPreferences("remote", MODE_PRIVATE).edit()
                        .putString("model_" + ip, model).apply();
                if (!ip.equals(appsLoadedForIp)) {
                    synchronized (currentApps) { currentApps.clear(); }
                    appsLoadedForIp = "";
                }
                injectorMode = false;
                try {
                    String devs = adb.shell("cat /proc/bus/input/devices");
                    if (devs.contains("sunxi-ir-uinput")) {
                        String event = findEventDevice(devs);
                        adbRaw.connect(ip, 5555);
                        rawStream = adbRaw.openRaw("shell:cat > /dev/input/" + event);
                    } else {
                        // SELinux bloqueia escrita em /dev/input e /dev/uhid (ex.: Izy Play):
                        // sobe um injetor persistente via app_process e manda os keycodes por ele.
                        String have = adb.shell("ls -l /data/local/tmp/inject.jar 2>/dev/null").trim();
                        if (!have.contains(" 1865 ")) {
                            adb.shell("echo " + INJECT_JAR_B64 + " | base64 -d > /data/local/tmp/inject.jar");
                        }
                        adbRaw.connect(ip, 5555);
                        rawStream = adbRaw.openRaw("shell:app_process -cp /data/local/tmp/inject.jar / Injector");
                        injectorMode = true;
                    }
                } catch (Exception e) {
                    rawStream = null;
                    injectorMode = false;
                }
                ui.post(() -> {
                    setStatus("Conectado", "Conectado (" + model + ") via " + ip);
                    // Se ele já estava na aba Mouse esperando conectar, o mouse sobe agora
                    // (antes o cartão ficava dizendo "conecta primeiro" com o topo conectado).
                    if (currentTab == TAB_MOUSE) ensureMouse();
                    else setMouseStatusReady();
                    updateSendDest();
                    if (currentTab == TAB_APPS) ensureAppsLoaded(false);
                    else if (appsStatus != null) appsStatus.setText("Toca na aba Apps pra ver os apps do " + model + ".");
                });
                startPolling();
            } catch (Exception e) {
                ui.post(() -> {
                    setStatus("Não conectou", "Falhou: " + e.getMessage() + " — confere se tá na mesma rede Wi-Fi e aceita o aviso na tela da TV, se aparecer.");
                    setMouseStatusReady();
                });
            }
        });
    }


    // ================= Descoberta automática na rede =================
    private void startDiscovery(final boolean auto) {
        if (scanning) return;
        scanning = true;
        if (discoveryStatus != null) discoveryStatus.setText("Procurando aparelhos na rede...");
        if (scanBtn != null) scanBtn.setText("Procurando...");
        if (!adb.connected) setStatus("Procurando aparelhos na rede...");
        io.execute(() -> {
            final List<String> found = scanNetwork();
            ui.post(() -> {
                scanning = false;
                if (scanBtn != null) scanBtn.setText("Procurar aparelhos na rede");
                renderDevices(found);
                if (adb.connected) {
                    if (discoveryStatus != null) discoveryStatus.setText(found.isEmpty()
                            ? "Nenhum aparelho na rede local — conexão atual mantida."
                            : found.size() + (found.size() == 1 ? " aparelho na rede. Toca nele pra trocar." : " aparelhos na rede. Toca em um pra trocar."));
                    return;
                }
                String saved = getSharedPreferences("remote", MODE_PRIVATE).getString("ip", "");
                if (found.isEmpty()) {
                    if (discoveryStatus != null) discoveryStatus.setText(
                            "Nenhum aparelho encontrado. Confere se a TV/projetor tá ligado, na mesma rede Wi-Fi e com a depuração ADB ligada — ou digita o IP abaixo.");
                    if (!adb.connected) setStatus("Nenhum aparelho encontrado na rede");
                } else if (found.contains(saved)) {
                    if (discoveryStatus != null) discoveryStatus.setText(
                            found.size() == 1 ? "Aparelho encontrado na rede." : found.size() + " aparelhos na rede — conectado no último usado, toca em outro pra trocar.");
                    if (!saved.equals(connectedIp) || !adb.connected) connectTo(saved);
                } else if (found.size() == 1) {
                    if (discoveryStatus != null) discoveryStatus.setText("Aparelho encontrado na rede.");
                    if (!found.get(0).equals(connectedIp) || !adb.connected) connectTo(found.get(0));
                } else {
                    if (discoveryStatus != null) discoveryStatus.setText(
                            "Achei " + found.size() + " aparelhos na rede. Toca em um pra conectar:");
                    if (!adb.connected) {
                        setStatus("Achei " + found.size() + " aparelhos — escolhe um na aba Mais");
                        if (auto) selectTab(TAB_MAIS);
                    }
                }
            });
        });
    }

    private void renderDevices(List<String> found) {
        if (devicesList == null) return;
        devicesList.removeAllViews();
        SharedPreferences prefs = getSharedPreferences("remote", MODE_PRIVATE);
        String saved = prefs.getString("ip", "");
        for (final String ip : found) {
            String model = prefs.getString("model_" + ip, "");
            String label = (model.isEmpty() ? "Aparelho" : model) + "  ·  " + ip;
            if (ip.equals(connectedIp) && adb.connected) label += "  ·  conectado";
            else if (ip.equals(saved)) label += "  ·  último usado";
            Button b = actionButton("●  " + label, BTN);
            b.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
            b.setPadding(dp(16), 0, dp(12), 0);
            if (ip.equals(connectedIp) && adb.connected) {
                b.setBackground(roundStroke(0xFF2A2140, 14, ACCENT));
            }
            tap(b, () -> connectTo(ip));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(52));
            lp.setMargins(0, dp(4), 0, dp(4));
            devicesList.addView(b, lp);
        }
    }

    /** Varre a sub-rede /24 do Wi-Fi procurando ADB (porta 5555) de verdade. */
    private List<String> scanNetwork() {
        final List<String> found = Collections.synchronizedList(new ArrayList<String>());
        String local = localIpv4();
        if (local == null) return found;
        String prefix = local.substring(0, local.lastIndexOf('.') + 1);
        int own = Integer.parseInt(local.substring(local.lastIndexOf('.') + 1));
        ExecutorService pool = Executors.newFixedThreadPool(64);
        final CountDownLatch latch = new CountDownLatch(253);
        for (int i = 1; i <= 254; i++) {
            if (i == own) continue;
            final String ip = prefix + i;
            pool.execute(() -> {
                try {
                    if (probeAdb(ip)) found.add(ip);
                } finally {
                    latch.countDown();
                }
            });
        }
        try { latch.await(8, TimeUnit.SECONDS); } catch (InterruptedException ignored) {}
        pool.shutdownNow();
        Collections.sort(found, new Comparator<String>() {
            @Override public int compare(String a, String b) {
                return Integer.parseInt(a.substring(a.lastIndexOf('.') + 1))
                        - Integer.parseInt(b.substring(b.lastIndexOf('.') + 1));
            }
        });
        return found;
    }

    /** Confirma que é ADB: manda o CNXN e espera AUTH/CNXN, sem pedir autorização. */
    private boolean probeAdb(String ip) {
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(ip, 5555), 350);
            socket.setSoTimeout(900);
            byte[] banner = "host::\0".getBytes("UTF-8");
            int cmd = 0x4e584e43; // CNXN
            long crc = 0;
            for (byte b : banner) crc += (b & 0xff);
            ByteBuffer h = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN);
            h.putInt(cmd).putInt(0x01000001).putInt(1048576)
             .putInt(banner.length).putInt((int) crc).putInt(cmd ^ 0xffffffff);
            OutputStream out = socket.getOutputStream();
            out.write(h.array());
            out.write(banner);
            out.flush();
            InputStream in = socket.getInputStream();
            byte[] header = new byte[24];
            int off = 0;
            while (off < 24) {
                int n = in.read(header, off, 24 - off);
                if (n < 0) return false;
                off += n;
            }
            int resp = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN).getInt();
            return resp == 0x48545541 || resp == 0x4e584e43; // AUTH ou CNXN
        } catch (Exception e) {
            return false;
        } finally {
            try { socket.close(); } catch (Exception ignored) {}
        }
    }

    private String localIpv4() {
        try {
            WifiManager wifi = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wifi != null) {
                int ipInt = wifi.getConnectionInfo().getIpAddress();
                if (ipInt != 0) {
                    return (ipInt & 0xff) + "." + ((ipInt >> 8) & 0xff) + "."
                            + ((ipInt >> 16) & 0xff) + "." + ((ipInt >> 24) & 0xff);
                }
            }
        } catch (Exception ignored) {}
        String fallback = null;
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                NetworkInterface ni = ifaces.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                String name = ni.getName().toLowerCase(Locale.US);
                if (name.startsWith("tun") || name.startsWith("ppp") || name.contains("tailscale")) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && addr.isSiteLocalAddress()) {
                        if (name.startsWith("wlan")) return addr.getHostAddress();
                        if (fallback == null) fallback = addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {}
        return fallback;
    }

    // ================= Apps do aparelho =================
    private void ensureAppsLoaded(boolean force) {
        if (!adb.connected) {
            if (appsStatus != null) appsStatus.setText("Conecta num aparelho primeiro — ele é achado sozinho na rede, ou digita o IP na aba Mais.");
            return;
        }
        if (appsLoading) return;
        synchronized (currentApps) {
            if (!force && connectedIp.equals(appsLoadedForIp) && !currentApps.isEmpty()) {
                renderApps();
                return;
            }
        }
        appsLoading = true;
        if (appsStatus != null) appsStatus.setText("Carregando os apps do aparelho...");
        if (appsRefreshBtn != null) appsRefreshBtn.setText("...");
        final String ip = connectedIp;
        final String locale = connectedLocale;
        polling = false; // libera o canal ADB pra listagem andar rápido
        io.execute(() -> {
            List<AppEntry> entries = null;
            try {
                String have = adb.shell("md5sum /data/local/tmp/apps.jar 2>/dev/null");
                if (!have.contains(APPS_JAR_MD5)) {
                    adb.shell("echo " + APPS_JAR_B64 + " | base64 -d > /data/local/tmp/apps.jar");
                }
                String arg = locale.matches("[a-z]{2,3}-[A-Z]{2}") ? " " + locale : "";
                String out = adb.shell("app_process -cp /data/local/tmp/apps.jar / AppsList" + arg);
                entries = parseApps(out);
                if (entries.isEmpty()) entries = null;
            } catch (Exception ignored) {
                entries = null;
            }
            if (entries == null) {
                try {
                    entries = fallbackApps();
                } catch (Exception ignored) {
                    entries = new ArrayList<>();
                }
            }
            final List<AppEntry> result = entries;
            ui.post(() -> {
                appsLoading = false;
                if (appsRefreshBtn != null) appsRefreshBtn.setText("Atualizar");
                if (!ip.equals(connectedIp)) { ensureAppsLoaded(true); return; }
                synchronized (currentApps) {
                    currentApps.clear();
                    currentApps.addAll(result);
                }
                appsLoadedForIp = result.isEmpty() ? "" : ip;
                renderApps();
                if (result.isEmpty() && appsStatus != null) {
                    appsStatus.setText("Não consegui listar os apps. Confere a conexão e toca em Atualizar.");
                }
            });
            startPolling();
        });
    }

    private List<AppEntry> parseApps(String out) {
        List<AppEntry> entries = new ArrayList<>();
        for (String line : out.split("\n")) {
            String[] parts = line.split("\t", -1);
            if (parts.length != 4) continue;
            Bitmap icon = null;
            if (!parts[3].equals("-") && parts[3].length() > 100) {
                try {
                    byte[] bytes = Base64.decode(parts[3], Base64.DEFAULT);
                    icon = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                } catch (Exception ignored) {}
            }
            entries.add(new AppEntry(parts[0], parts[1], parts[2], icon));
        }
        return entries;
    }

    /** Plano B sem o helper: componentes via cmd package, nome aproximado. */
    private List<AppEntry> fallbackApps() throws Exception {
        Map<String, AppEntry> byPackage = new LinkedHashMap<>();
        String[] categories = {"android.intent.category.LEANBACK_LAUNCHER", "android.intent.category.LAUNCHER"};
        for (String category : categories) {
            String out = adb.shell("cmd package query-activities --brief -a android.intent.action.MAIN -c " + category);
            for (String line : out.split("\n")) {
                String component = line.trim();
                int slash = component.indexOf('/');
                if (slash <= 0 || component.contains(" ")) continue;
                String pkg = component.substring(0, slash);
                String act = component.substring(slash + 1);
                if (act.startsWith(".")) act = pkg + act;
                if (!byPackage.containsKey(pkg)) {
                    byPackage.put(pkg, new AppEntry(prettyAppName(pkg), pkg, act, null));
                }
            }
        }
        List<AppEntry> entries = new ArrayList<>(byPackage.values());
        Collections.sort(entries, new Comparator<AppEntry>() {
            @Override public int compare(AppEntry a, AppEntry b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        return entries;
    }

    private String prettyAppName(String pkg) {
        Map<String, String> known = new LinkedHashMap<>();
        known.put("com.google.android.youtube.tv", "YouTube");
        known.put("com.google.android.youtube", "YouTube");
        known.put("com.android.vending", "Google Play Store");
        known.put("com.android.tv.settings", "Configurações");
        known.put("com.droidlogic.tv.settings", "Configurações da TV");
        known.put("com.netflix.ninja", "Netflix");
        known.put("com.amazon.amazonvideo.livingroom", "Prime Video");
        known.put("com.globo.globotv", "Globoplay");
        known.put("com.spotify.tv.android", "Spotify");
        known.put("com.tailscale.ipn", "Tailscale");
        if (known.containsKey(pkg)) return known.get(pkg);
        String last = pkg.substring(pkg.lastIndexOf('.') + 1);
        if (last.isEmpty()) return pkg;
        return Character.toUpperCase(last.charAt(0)) + last.substring(1);
    }

    private void renderApps() {
        if (appsGrid == null) return;
        String filter = appsSearch == null ? "" : appsSearch.getText().toString().trim().toLowerCase(Locale.US);
        List<AppEntry> visible = new ArrayList<>();
        synchronized (currentApps) {
            for (AppEntry e : currentApps) {
                if (filter.isEmpty() || e.label.toLowerCase(Locale.US).contains(filter)) visible.add(e);
            }
            if (appsStatus != null && !currentApps.isEmpty()) {
                appsStatus.setText(currentApps.size() + " apps · toca em um pra abrir no aparelho");
            }
        }
        appsGrid.removeAllViews();
        for (int i = 0; i < visible.size(); i += 3) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            for (int j = 0; j < 3; j++) {
                if (i + j < visible.size()) {
                    rowLayout.addView(appCell(visible.get(i + j)),
                            new LinearLayout.LayoutParams(0, -2, 1f));
                } else {
                    rowLayout.addView(new View(this), new LinearLayout.LayoutParams(0, -2, 1f));
                }
            }
            appsGrid.addView(rowLayout);
        }
    }

    private View appCell(final AppEntry entry) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setBackground(roundStroke(CARD, 18, BORDER));
        cell.setElevation(dp(3));
        cell.setPadding(dp(8), dp(14), dp(8), dp(12));
        LinearLayout.LayoutParams cellLp = new LinearLayout.LayoutParams(0, -2, 1f);
        cellLp.setMargins(dp(4), dp(4), dp(4), dp(4));
        cell.setLayoutParams(cellLp);

        if (entry.icon != null) {
            ImageView img = new ImageView(this);
            img.setImageBitmap(entry.icon);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            cell.addView(img, new LinearLayout.LayoutParams(dp(56), dp(56)));
        } else {
            TextView letter = text(entry.label.isEmpty() ? "?" : entry.label.substring(0, 1).toUpperCase(Locale.US), 24, TEXT, true);
            letter.setGravity(Gravity.CENTER);
            letter.setBackground(gradient(ACCENT, ACCENT2, 16));
            cell.addView(letter, new LinearLayout.LayoutParams(dp(56), dp(56)));
        }
        TextView label = text(entry.label, 12, TEXT, false);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(2);
        label.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(-1, -2);
        labelLp.topMargin = dp(8);
        cell.addView(label, labelLp);
        tap(cell, () -> launchApp(entry));
        return cell;
    }

    private void launchApp(final AppEntry entry) {
        if (!adb.connected) { toast("Não conectado"); return; }
        if (!entry.pkg.matches("[A-Za-z0-9._]+") || !entry.activity.matches("[A-Za-z0-9._$]+")) return;
        toast("Abrindo " + entry.label + " no aparelho...");
        io.execute(() -> {
            try {
                String out = adb.shell("input keyevent 224; am start -n '"
                        + entry.pkg + "/" + entry.activity + "' 2>&1");
                if (out.contains("Error") || out.contains("Exception")) {
                    String monkey = adb.shell("monkey -p " + entry.pkg
                            + " -c android.intent.category.LEANBACK_LAUNCHER 1 2>&1");
                    if (monkey.contains("No activities")) {
                        adb.shell("monkey -p " + entry.pkg
                                + " -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1");
                    }
                }
            } catch (Exception e) {
                ui.post(() -> toast("Não consegui abrir o " + entry.label));
            }
        });
    }

    private void startPolling() {
        if (polling) return;
        polling = true;
        io.execute(() -> {
            while (polling && adb.connected) {
                try {
                    String out = adb.shell("cat /proc/uptime; dumpsys media_session | grep -E 'state=PlaybackState|metadata:' | head -8");
                    updateMedia(out);
                } catch (Exception e) {
                    ui.post(() -> setStatus("Conexão caiu. Toca em Conectar de novo."));
                    break;
                }
                try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
            }
            polling = false;
        });
    }

    private void updateMedia(String out) {
        // Pick the session with the most "active" state (3=playing, 2=paused)
        Pattern statePat = Pattern.compile("state=PlaybackState \\{state=(\\d+), position=(\\d+), buffered position=\\d+, speed=([0-9.]+), updated=(\\d+)");
        Pattern metaPat = Pattern.compile("metadata: size=\\d+, description=(.*)");
        double uptimeMs = 0;
        Matcher up = Pattern.compile("^(\\d+\\.\\d+)").matcher(out);
        if (up.find()) uptimeMs = Double.parseDouble(up.group(1)) * 1000;

        String[] lines = out.split("\n");
        int bestState = -1; long bestPos = 0; String bestTitle = null;
        String pendingTitle = null;
        for (String line : lines) {
            Matcher sm = statePat.matcher(line);
            if (sm.find()) {
                int st = Integer.parseInt(sm.group(1));
                long pos = Long.parseLong(sm.group(2));
                double speed = Double.parseDouble(sm.group(3));
                long updated = Long.parseLong(sm.group(4));
                if (st == 3 && speed > 0 && uptimeMs > updated) {
                    pos += (long) ((uptimeMs - updated) * speed);
                }
                if (st == 3 || (st == 2 && bestState != 3)) {
                    bestState = st; bestPos = pos; pendingTitle = null;
                }
            }
            Matcher mm = metaPat.matcher(line);
            if (mm.find() && bestState != -1 && pendingTitle == null) {
                pendingTitle = mm.group(1).trim();
                if (!pendingTitle.equals("null") && !pendingTitle.isEmpty()) bestTitle = pendingTitle;
            }
        }
        final int st = bestState; final long pos = bestPos; final String title = bestTitle;
        lastState = st;
        ui.post(() -> {
            if (st == 3 || st == 2) {
                String t = title != null ? title : "Tocando agora";
                String p = (st == 3 ? "▶ Tocando · " : "⏸ Pausado · ") + fmtTime(pos);
                String glyph = st == 3 ? "⏸" : "▶";
                if (mediaTitle != null) mediaTitle.setText(t);
                if (mediaPos != null) mediaPos.setText(p);
                if (playPauseBtn != null) playPauseBtn.setText(glyph);
                if (mediaTitle2 != null) mediaTitle2.setText(t);
                if (mediaPos2 != null) mediaPos2.setText(p);
                if (playPauseBtn2 != null) playPauseBtn2.setText(glyph);
            } else {
                if (mediaTitle != null) mediaTitle.setText("Nada tocando");
                if (mediaPos != null) mediaPos.setText("Toque em Mídia para os controles completos");
                if (playPauseBtn != null) playPauseBtn.setText("▶");
                if (mediaTitle2 != null) mediaTitle2.setText("Nada tocando");
                if (mediaPos2 != null) mediaPos2.setText("");
                if (playPauseBtn2 != null) playPauseBtn2.setText("▶");
            }
        });
    }

    private String fmtTime(long ms) {
        long s = ms / 1000;
        if (s >= 3600) return String.format(Locale.US, "%d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
        return String.format(Locale.US, "%d:%02d", s / 60, s % 60);
    }

    private void key(int code) {
        if (code == 176) { // Ajustes: tecla não abre nada na maioria das caixas
            shell("am start -n com.android.tv.settings/.MainSettings || am start -a android.settings.SETTINGS");
            return;
        }
        AdbClient.RawStream rs = rawStream;
        if (rs == null) { shell("input keyevent " + code); return; }
        if (injectorMode) {
            io.execute(() -> {
                try {
                    rs.write((code + "\n").getBytes("UTF-8"));
                } catch (Exception e) {
                    rawStream = null;
                    shell("input keyevent " + code);
                }
            });
            return;
        }
        int linux = (code == 26 || code == 224) ? 116 : code;
        io.execute(() -> {
            try {
                rs.write(inputEvent(1, linux, 1));
                rs.write(inputEvent(0, 0, 0));
                rs.write(inputEvent(1, linux, 0));
                rs.write(inputEvent(0, 0, 0));
            } catch (Exception e) {
                rawStream = null;
                shell("input keyevent " + code);
            }
        });
    }

    private static byte[] inputEvent(int type, int code, int value) {
        java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(16).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        b.putInt(0); b.putInt(0);
        b.putShort((short) type); b.putShort((short) code); b.putInt(value);
        return b.array();
    }

    private static String findEventDevice(String devices) {
        String[] blocks = devices.split("\n\n");
        for (String block : blocks) {
            if (block.contains("sunxi-ir-uinput")) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("event(\\d+)").matcher(block);
                if (m.find()) return "event" + m.group(1);
            }
        }
        return "event6";
    }

    /** FF/RW keyevents jump ~10s in most apps; for 5s we send the key and rely on app step, documented in UI. */
    private void seekSeconds(int seconds) {
        // cmd media_session não existe em várias TV boxes (ex.: IZY01);
        // FF/RW injetado funciona em qualquer aparelho.
        key(seconds > 0 ? 90 : 89);
    }

    private void sendText() {
        String t = textField.getText().toString();
        if (t.isEmpty()) return;
        StringBuilder enc = new StringBuilder();
        for (char c : t.toCharArray()) {
            if (c == ' ') enc.append("%s");
            else if ("\\\"'`$&|;<>*?~#()[]{}".indexOf(c) >= 0) enc.append('\\').append(c);
            else enc.append(c);
        }
        shell("input text \"" + enc + "\"");
        textField.setText("");
    }

    private void shell(String cmd) {
        io.execute(() -> {
            try {
                if (!adb.connected) { ui.post(() -> toast("Não conectado")); return; }
                adb.shell(cmd);
            } catch (Exception e) {
                ui.post(() -> setStatus("Erro", "Erro: " + e.getMessage()));
            }
        });
    }

    // ================= UI helpers =================
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private GradientDrawable bgGradient() {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF15101F, BG, 0xFF0E0B16});
        return g;
    }

    private GradientDrawable gradient(int start, int end, int radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{start, end});
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private GradientDrawable round(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private GradientDrawable roundStroke(int color, int radiusDp, int strokeColor) {
        GradientDrawable g = round(color, radiusDp);
        g.setStroke(Math.max(1, dp(1)), strokeColor);
        return g;
    }

    private GradientDrawable btnBg() {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{BTN2, BTN});
        g.setCornerRadius(dp(14));
        g.setStroke(Math.max(1, dp(1)), BORDER);
        return g;
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(3), 0, dp(3));
        return t;
    }

    private TextView sectionTitle(String s) {
        TextView t = text(s, 16, TEXT, true);
        t.setPadding(0, 0, 0, dp(6));
        return t;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setPadding(0, dp(3), 0, dp(3));
        return l;
    }

    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{CARD2, CARD});
        g.setCornerRadius(dp(24));
        g.setStroke(Math.max(1, dp(1)), BORDER);
        l.setBackground(g);
        l.setElevation(dp(5));
        l.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(12);
        l.setLayoutParams(p);
        return l;
    }

    private LinearLayout.LayoutParams weightedBtn() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(54), 1f);
        p.setMargins(dp(4), dp(4), dp(4), dp(4));
        return p;
    }

    private Button actionButton(String label, int color) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(TEXT);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setBackground(color == BTN ? btnBg() : roundStroke(color, 14, BORDER));
        b.setElevation(dp(3));
        return b;
    }

    private Button keyBtn(String label, int code, int sizeDp, boolean repeat) {
        Button b = actionButton(label, BTN);
        b.setTextSize(20);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{BTN2, BTN});
        g.setCornerRadius(dp(sizeDp / 2));
        g.setStroke(Math.max(1, dp(1)), BORDER);
        b.setBackground(g);
        press(b, () -> key(code), repeat);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp));
        p.setMargins(dp(6), dp(5), dp(6), dp(5));
        b.setLayoutParams(p);
        return b;
    }

    private Button mediaBtn(String label, int code, int heightDp) {
        Button b = actionButton(label, BTN);
        b.setTextSize(15);
        press(b, () -> {
            if (code == 90) seekSeconds(10);
            else if (code == 89) seekSeconds(-10);
            else key(code);
        }, false);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(heightDp), 1f);
        p.setMargins(dp(4), dp(4), dp(4), dp(4));
        b.setLayoutParams(p);
        return b;
    }

    private LinearLayout buttonRow(String[] labels, int[] codes) {
        LinearLayout r = row();
        for (int i = 0; i < labels.length; i++) {
            if (codes[i] < 0) {
                View spacer = new View(this);
                LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, dp(54), 1f);
                sp.setMargins(dp(4), dp(4), dp(4), dp(4));
                r.addView(spacer, sp);
                continue;
            }
            final int code = codes[i];
            boolean repeat = code == 24 || code == 25 || code == 166 || code == 167;
            Button b = actionButton(labels[i], BTN);
            press(b, () -> key(code), repeat);
            r.addView(b, weightedBtn());
        }
        return r;
    }

    private LinearLayout centered(View v) {
        LinearLayout l = row();
        l.setGravity(Gravity.CENTER);
        l.addView(v);
        return l;
    }

    /**
     * Toque de verdade (solta pra valer): só dispara no clique, então rolar a
     * página por cima do item não aciona nada — a rolagem cancela o clique.
     * Usado nos apps e nos botões das abas Apps/Mais. As teclas do controle
     * seguem instantâneas no press() abaixo.
     */
    private void tap(View v, Runnable action) {
        v.setOnClickListener(view -> {
            vibrate();
            action.run();
        });
        v.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(70).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
                    break;
            }
            return false; // deixa o clique e a rolagem funcionarem normalmente
        });
    }

    /** Toque com escala 0.96 + vibração curta; repete ao segurar se repeat=true. */
    private void press(View v, Runnable action, boolean repeat) {
        final Handler handler = new Handler(Looper.getMainLooper());
        final Runnable[] repeater = new Runnable[1];
        repeater[0] = () -> {
            vibrateTick();
            action.run();
            handler.postDelayed(repeater[0], 90);
        };
        v.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(70).start();
                    vibrate();
                    action.run();
                    if (repeat) handler.postDelayed(repeater[0], 400);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    handler.removeCallbacks(repeater[0]);
                    view.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
                    return true;
                default:
                    return true;
            }
        });
    }

    /** Sensação de toque: pulso curto e firme ao apertar qualquer botão. */
    private void vibrate() { vibratePulse(28, 230); }

    /** Pulso leve a cada repetição ao segurar D-pad/volume. */
    private void vibrateTick() { vibratePulse(10, 140); }

    private void vibratePulse(long ms, int amplitude) {
        try {
            Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, amplitude));
            }
        } catch (Exception ignored) {}
    }

    private void setStatus(String s) { setStatus(s, s); }

    /** Topo mostra o status simples; o detalhe técnico (modelo/IP) fica na aba Mais. */
    private void setStatus(String s, String detail) {
        if (status != null) status.setText(s);
        if (statusDetail != null) statusDetail.setText(detail);
        if (statusDot != null) {
            int color = s.startsWith("Conectado") ? GREEN
                    : s.startsWith("Conectando") ? AMBER : RED;
            statusDot.setBackground(round(color, 999));
        }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
