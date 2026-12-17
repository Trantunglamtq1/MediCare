package com.medicare.patients.adapter.in.web;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.databind.JsonNode;
import com.medicare.identity.application.model.SessionIdentity;
import com.medicare.patients.application.model.*;
import com.medicare.patients.application.usecase.*;
import com.medicare.patients.domain.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/api/v1/me/profile")
public class OwnProfileController {
    private final GetOwnProfile get; private final UpdateOwnProfile update;
    public OwnProfileController(GetOwnProfile get, UpdateOwnProfile update) { this.get = get; this.update = update; }
    public record ProfileResponse(long accountId, long patientId, String patientCode, String email,
                                  String fullName, String birthDate, String sex, String phone, String address) {
        static ProfileResponse of(OwnProfileView view) {
            return new ProfileResponse(view.accountId(), view.patientId(), view.patientCode(), view.email(),
                    view.fullName(), view.birthDate(), view.sex(), view.phone(), view.address());
        }
    }
    public record PatchRequest(JsonNode value) {
        @JsonCreator(mode = JsonCreator.Mode.DELEGATING) public PatchRequest(JsonNode value) { this.value = value; }
        @Override public String toString() { return "OwnProfilePatchRequest[redacted]"; }
    }
    private OwnProfileActor actor(SessionIdentity identity) { return new OwnProfileActor(identity.id(), identity.roles()); }
    @GetMapping public ProfileResponse get(@AuthenticationPrincipal SessionIdentity identity) {
        return ProfileResponse.of(get.execute(actor(identity)));
    }
    @PatchMapping public ProfileResponse update(@AuthenticationPrincipal SessionIdentity identity, @RequestBody PatchRequest body) {
        JsonNode node = body.value();
        if (node == null || !node.isObject()) throw new OwnProfileFailure("INVALID_INPUT");
        Set<String> fields = new HashSet<>(); node.fieldNames().forEachRemaining(fields::add);
        var patch = new OwnProfilePatch(fields, text(node, "fullName"), text(node, "birthDate"),
                text(node, "sex"), text(node, "phone"), text(node, "address"));
        return ProfileResponse.of(update.execute(actor(identity), patch));
    }
    private String text(JsonNode node, String field) {
        if (!node.has(field) || node.get(field).isNull()) return null;
        if (!node.get(field).isTextual()) throw new OwnProfileFailure("INVALID_INPUT");
        return node.get(field).textValue();
    }
}
