package com.medicare.followup.application.port.out;

import com.medicare.followup.application.model.FollowUpOrder;
import java.util.List;

public interface FollowUpRepository {
    FollowUpOrder create(long doctorUserId, FollowUpOrder draft);
    List<FollowUpOrder> listForDoctor(long doctorUserId, int limit, int offset);
    List<FollowUpOrder> listForPatient(long patientUserId, int limit, int offset);
}
