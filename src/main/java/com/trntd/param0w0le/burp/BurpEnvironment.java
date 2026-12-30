package com.trntd.param0w0le.burp;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.collaborator.CollaboratorClient;
import burp.api.montoya.collaborator.InteractionFilter;
import burp.api.montoya.core.BurpSuiteEdition;
import burp.api.montoya.core.Range;
import burp.api.montoya.scanner.AuditConfiguration;
import burp.api.montoya.scanner.BuiltInAuditConfiguration;
import com.trntd.param0w0le.net.Req;
import com.trntd.param0w0le.scan.Environment;

import java.util.List;

/** Collaborator va active scan. Ban Community khong co hai thu nay. */
final class BurpEnvironment implements Environment {

    private final MontoyaApi api;
    private final boolean pro;
    private CollaboratorClient client;
    private boolean noClient;

    BurpEnvironment(MontoyaApi api) {
        this.api = api;
        this.pro = api.burpSuite().version().edition() != BurpSuiteEdition.COMMUNITY_EDITION;
    }

    private synchronized CollaboratorClient client() {
        if (client == null && !noClient && pro) {
            try {
                client = api.collaborator().createClient();
            } catch (RuntimeException e) {
                // nguoi dung tat Collaborator trong cai dat cua Burp
                noClient = true;
            }
        }
        return client;
    }

    @Override
    public String callbackAddress() {
        try {
            return client() == null ? null : client().generatePayload().toString();
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Override
    public boolean calledBack(String address) {
        try {
            return client() != null && !client().getInteractions(InteractionFilter.interactionPayloadFilter(address)).isEmpty();
        } catch (RuntimeException e) {
            return false;
        }
    }

    @Override
    public boolean activeScan(Req req, int from, int to) {
        if (!pro) return false;
        api.scanner().startAudit(AuditConfiguration.auditConfiguration(BuiltInAuditConfiguration.LEGACY_ACTIVE_AUDIT_CHECKS))
                .addRequest(Messages.toBurp(req), List.of(Range.range(from, to)));
        return true;
    }
}
