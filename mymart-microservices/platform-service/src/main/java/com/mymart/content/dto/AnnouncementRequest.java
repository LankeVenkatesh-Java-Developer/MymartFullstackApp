package com.mymart.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnnouncementRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 150)
    private String title;

    @NotBlank(message = "Message is required")
    private String message;

    @NotBlank(message = "Category is required")
    @Size(max = 30)
    private String category;

    private Integer priority;

    @Size(max = 500)
    private String redirectUrl;

    private Boolean active;

    private LocalDateTime startDate;

    private LocalDateTime endDate;
}
