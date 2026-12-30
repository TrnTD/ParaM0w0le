package com.trntd.param0w0le.scan.check;

import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.InsertionPoint;
import com.trntd.param0w0le.scan.ScanContext;
import com.trntd.param0w0le.scan.inject.InjectionCheck;

import java.util.List;

/** Danh sach cac phep kiem tra theo param. */
public final class ParamChecks {

    private static final List<ParamCheck> ALL = List.of(new UnkeyedParamCheck(), new FatGetCheck(),
            new NormalisedParamCheck(), new RailsCheck(), new TransformCheck(), new InjectionCheck());

    private ParamChecks() { }

    public static ParamCheck of(ScanKind kind) {
        return ALL.stream().filter(x -> x.kind() == kind).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Not a param scan: " + kind));
    }

    /** Chay het tren mot input vua do ra. */
    public static void runAll(ScanContext c, Req base, InsertionPoint p) {
        for (ParamCheck check : ALL) check.check(c, base, p);
    }
}
