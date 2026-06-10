package com.taskmanager.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

public class TeamRequest {

    @Data
    public static class Create {
        @NotBlank
        @Size(max = 100)
        private String name;

        private String description;
    }

    @Data
    public static class Update {
        @Size(max = 100)
        private String name;

        private String description;
    }

    @Data
    public static class Join {
        @NotBlank
        private String inviteCode;
    }
}
