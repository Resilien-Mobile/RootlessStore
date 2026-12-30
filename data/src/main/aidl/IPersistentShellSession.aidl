/** 一个句柄管理一个常驻 sh。连续命令使用同一个应用端回调。 */
interface IPersistentShellSession {

    /** 一次提交完整命令。首次写入时绑定回调，写入后即可返回。 */
    void executeCommand(
        String shellCommand,
        IPersistentShellCallback callback
    );

    oneway void kill();

}