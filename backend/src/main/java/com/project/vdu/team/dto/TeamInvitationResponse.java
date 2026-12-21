package com.project.vdu.team.dto;

import java.time.Instant;

public record TeamInvitationResponse(String invitationLink, Instant expiresAt) {
}
