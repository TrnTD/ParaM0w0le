package com.trntd.param0w0le.scan.followup;

import com.trntd.param0w0le.diff.Confirmer;
import com.trntd.param0w0le.diff.Profile;
import com.trntd.param0w0le.scan.guess.Marker;
import com.trntd.param0w0le.scan.mutate.HeaderMutation;

/** Mot ten da duoc xac nhan, kem bang chung. mutation = null khi gui dung chuan. */
public record FoundInput(String entry, HeaderMutation mutation, Confirmer.Result proof, Profile worked, Profile failed) {

    public String name() { return Marker.nameOf(entry); }
}
