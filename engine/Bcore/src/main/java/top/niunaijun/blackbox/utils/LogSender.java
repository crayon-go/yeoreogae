package top.niunaijun.blackbox.utils;

import java.io.File;

/**
 * [여러개 수정] 원본은 크래시 시 전체 logcat 을 외부 서버(vercel → 텔레그램)로 업로드했음.
 * 개인정보 보호를 위해 네트워크 전송 코드를 제거함. 오류 기록은 앱의 "오류 기록 보내기"에서
 * 사용자가 직접 공유할 때만 기기 밖으로 나감.
 */
public class LogSender {
    public static String send(String chatId, File logFile, String caption) {
        return "disabled";
    }
}
