package com.trntd.param0w0le.scan.ssrf;

import com.trntd.param0w0le.scan.Scan;
import com.trntd.param0w0le.scan.ScanContext;

/** Di thang vao buoc tim host noi bo, khong can kiem tra dinh tuyen truoc. */
public final class InternalHostScan implements Scan {

    @Override
    public void run(ScanContext c) { new HostMiner(c).mine(100); }
}
