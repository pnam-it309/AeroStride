package com.example.be.core.customer.doitra.model.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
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
public class CustomerDoiTraRequest {

    @NotBlank(message = "Thiếu mã hóa đơn.")
    private String idHoaDon;

    private String idChiTietSanPham;

    @NotBlank(message = "Thiếu loại yêu cầu (DOI_SIZE hoặc TRA_HANG).")
    @Pattern(regexp = "DOI_SIZE|TRA_HANG", message = "Loại yêu cầu không hợp lệ (DOI_SIZE hoặc TRA_HANG).")
    private String loaiYeuCau;

    @Min(value = 1, message = "Số lượng đổi/trả phải tối thiểu là 1.")
    @Builder.Default
    private Integer soLuong = 1;

    private String sizeMongMuon;

    @NotBlank(message = "Vui lòng nhập lý do đổi/trả.")
    @Size(min = 5, max = 1000, message = "Lý do đổi/trả phải từ 5 đến 1000 ký tự.")
    private String lyDo;
}
