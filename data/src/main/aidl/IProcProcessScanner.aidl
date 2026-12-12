import com.baidaidai.rootless_store.data.process.shizuku.dto.ProcProcessDetailsDto;

interface IProcProcessScanner {

    void scan(IProcProcessScannerCallback callback);

    ProcProcessDetailsDto findProcessDetails(int processPid);

}
