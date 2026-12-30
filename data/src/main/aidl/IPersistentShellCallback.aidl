/** 同一常驻 Shell 复用一个回调。两个输出方法每次接收一整行，退出通知只在进程结束时发送。 */
oneway interface IPersistentShellCallback {

    void onResult(
        String result
    );

    void onError(
        String error
    );

    void onProcessExited(
        int exitCode
    );

}
