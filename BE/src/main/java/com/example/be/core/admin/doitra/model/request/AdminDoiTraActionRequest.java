package com.example.be.core.admin.doitra.model.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminDoiTraActionRequest {

    @Size(max = 1000, message = "Ghi chú không được vượt quá 1000 ký tự.")
    private String ghiChuAdmin;
}
