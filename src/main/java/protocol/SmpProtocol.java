package protocol;

public final class SmpProtocol {

    // ** CLIENT REQUEST CODES **
    public static final int LOGIN_REQUEST        = 100;
    public static final int UPLOAD_REQUEST       = 200;
    public static final int DOWNLOAD_ALL_REQUEST = 300;
    public static final int DOWNLOAD_ONE_REQUEST = 400;
    public static final int LOGOFF_REQUEST       = 500;

    // ** SERVER RESPONSE CODES **
    public static final int LOGIN_SUCCESS        = 101;
    public static final int LOGIN_FAILURE        = 102;
    public static final int UPLOAD_SUCCESS       = 201;
    public static final int UPLOAD_FAILURE       = 202;
    public static final int DOWNLOAD_ALL_SUCCESS = 301;
    public static final int DOWNLOAD_ONE_SUCCESS = 401;
    public static final int DOWNLOAD_ONE_FAILURE = 402;
    public static final int LOGOFF_SUCCESS       = 501;
    public static final int UNKNOWN_REQUEST      = 999;

    public static final String FIELD_SEP    = "\t";
    public static final int    DEFAULT_PORT = 3000;

    private SmpProtocol() {}

    public static int getCode(String responseLine) {
        String first = responseLine.split(" ", 2)[0];
        return Integer.parseInt(first);
    }

    public static String getContent(String responseLine) {
        int space = responseLine.indexOf(' ');
        return space >= 0 ? responseLine.substring(space + 1) : "";
    }
}
