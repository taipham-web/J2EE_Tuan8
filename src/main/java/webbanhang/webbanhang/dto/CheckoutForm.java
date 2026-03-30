package webbanhang.webbanhang.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CheckoutForm {

    @NotBlank(message = "Vui long nhap ho ten nguoi nhan")
    @Size(max = 120, message = "Ho ten khong duoc vuot qua 120 ky tu")
    private String receiverName;

    @NotBlank(message = "Vui long nhap so dien thoai")
    @Size(max = 30, message = "So dien thoai khong hop le")
    private String receiverPhone;

    @NotBlank(message = "Vui long nhap email")
    @Email(message = "Email khong hop le")
    @Size(max = 120, message = "Email khong duoc vuot qua 120 ky tu")
    private String receiverEmail;

    @NotBlank(message = "Vui long nhap dia chi giao hang")
    @Size(max = 300, message = "Dia chi khong duoc vuot qua 300 ky tu")
    private String shippingAddress;

    @Size(max = 500, message = "Ghi chu khong duoc vuot qua 500 ky tu")
    private String note;

    @NotBlank(message = "Vui long chon hinh thuc thanh toan")
    private String paymentMethod;
}
