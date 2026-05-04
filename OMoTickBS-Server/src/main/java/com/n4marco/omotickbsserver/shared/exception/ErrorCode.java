package com.n4marco.omotickbsserver.shared.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    // Auth
    UNAUTHORIZED("ERR_UNAUTHORIZED", "Vui lòng đăng nhập để tiếp tục.", HttpStatus.UNAUTHORIZED),
    FORBIDDEN("ERR_FORBIDDEN", "Bạn không có quyền thực hiện thao tác này.", HttpStatus.FORBIDDEN),
    TOKEN_EXPIRED("ERR_TOKEN_EXPIRED", "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.", HttpStatus.UNAUTHORIZED),
    INVALID_CREDENTIALS("ERR_INVALID_CREDENTIALS", "Email hoặc mật khẩu không đúng.", HttpStatus.UNAUTHORIZED),
    EMAIL_ALREADY_EXISTS("ERR_EMAIL_ALREADY_EXISTS", "Email đã được sử dụng.", HttpStatus.CONFLICT),
    ACCOUNT_LOCKED("ERR_ACCOUNT_LOCKED", "Tài khoản của bạn đã bị khóa.", HttpStatus.UNAUTHORIZED),
    
    // Booking / Seat
    SEAT_ALREADY_HELD("ERR_SEAT_ALREADY_HELD", "Ghế đã được người khác giữ. Vui lòng chọn ghế khác.", HttpStatus.CONFLICT),
    SEAT_NOT_AVAILABLE("ERR_SEAT_NOT_AVAILABLE", "Ghế không còn khả dụng.", HttpStatus.BAD_REQUEST),
    BOOKING_EXPIRED("ERR_BOOKING_EXPIRED", "Đơn đặt vé đã hết hạn.", HttpStatus.BAD_REQUEST),
    BOOKING_NOT_FOUND("ERR_BOOKING_NOT_FOUND", "Không tìm thấy đơn đặt vé.", HttpStatus.NOT_FOUND),
    MAX_TICKETS_EXCEEDED("ERR_MAX_TICKETS_EXCEEDED", "Số lượng vé vượt quá giới hạn cho phép.", HttpStatus.BAD_REQUEST),

    // Payment
    PAYMENT_FAILED("ERR_PAYMENT_FAILED", "Thanh toán thất bại. Vui lòng thử lại.", HttpStatus.BAD_REQUEST),
    PAYMENT_ALREADY_PROCESSED("ERR_PAYMENT_ALREADY_PROCESSED", "Giao dịch đã được xử lý.", HttpStatus.CONFLICT),
    PAYMENT_CANCELLED("ERR_PAYMENT_CANCELLED", "Giao dịch đã bị hủy.", HttpStatus.BAD_REQUEST),

    // KYB / Cinema / Brand
    KYB_INVALID_STATE("ERR_KYB_INVALID_STATE", "Thao tác không hợp lệ với trạng thái hồ sơ hiện tại.", HttpStatus.BAD_REQUEST),
    CINEMA_NOT_ACTIVE("ERR_CINEMA_NOT_ACTIVE", "Rạp chiếu chưa hoạt động.", HttpStatus.BAD_REQUEST),
    ROOM_CONFLICT("ERR_ROOM_CONFLICT", "Phòng chiếu đã có lịch trong khung giờ này.", HttpStatus.CONFLICT),
    BRAND_NOT_PENDING("ERR_BRAND_NOT_PENDING", "Thương hiệu chưa được duyệt hoặc không ở trạng thái PENDING.", HttpStatus.BAD_REQUEST),
    BRAND_NO_OWNER("ERR_BRAND_NO_OWNER", "Thương hiệu không có chủ sở hữu.", HttpStatus.BAD_REQUEST),
    CINEMA_NOT_PENDING("ERR_CINEMA_NOT_PENDING", "Rạp chiếu không ở trạng thái PENDING.", HttpStatus.BAD_REQUEST),
    REJECT_REASON_REQUIRED("ERR_REJECT_REASON_REQUIRED", "Lý do từ chối không được để trống.", HttpStatus.BAD_REQUEST),
    BRAND_NAME_TAKEN("ERR_BRAND_NAME_TAKEN", "Tên thương hiệu đã được sử dụng.", HttpStatus.CONFLICT),
    BRAND_NOT_DRAFT("ERR_BRAND_NOT_DRAFT", "Hồ sơ thương hiệu không ở trạng thái nháp.", HttpStatus.BAD_REQUEST),
    BRAND_NOT_FOUND("ERR_BRAND_NOT_FOUND", "Không tìm thấy thương hiệu.", HttpStatus.NOT_FOUND),
    BRAND_FORBIDDEN("ERR_BRAND_FORBIDDEN", "Không có quyền thao tác trên thương hiệu này.", HttpStatus.FORBIDDEN),
    BRAND_PENDING_REVIEW("ERR_BRAND_PENDING_REVIEW", "Thương hiệu đang chờ duyệt.", HttpStatus.BAD_REQUEST),
    CINEMA_NOT_FOUND("ERR_CINEMA_NOT_FOUND", "Không tìm thấy rạp chiếu.", HttpStatus.NOT_FOUND),
    CINEMA_NOT_DRAFT("ERR_CINEMA_NOT_DRAFT", "Rạp chiếu không ở trạng thái nháp.", HttpStatus.BAD_REQUEST),
    CINEMA_FORBIDDEN("ERR_CINEMA_FORBIDDEN", "Không có quyền thao tác trên rạp chiếu này.", HttpStatus.FORBIDDEN),

    // Movie
    MOVIE_NOT_FOUND("ERR_MOVIE_NOT_FOUND", "Không tìm thấy phim.", HttpStatus.NOT_FOUND),
    MOVIE_NOT_ASSIGNED("ERR_MOVIE_NOT_ASSIGNED", "Phim chưa được phân phối cho rạp này.", HttpStatus.BAD_REQUEST),

    // Loyalty / Voucher
    INSUFFICIENT_POINTS("ERR_INSUFFICIENT_POINTS", "Điểm tích lũy không đủ.", HttpStatus.BAD_REQUEST),
    VOUCHER_INVALID("ERR_VOUCHER_INVALID", "Voucher không hợp lệ hoặc đã được sử dụng.", HttpStatus.BAD_REQUEST),
    VOUCHER_EXPIRED("ERR_VOUCHER_EXPIRED", "Voucher đã hết hạn.", HttpStatus.BAD_REQUEST),

    // File / Upload
    FILE_TOO_LARGE("ERR_FILE_TOO_LARGE", "Kích thước tệp quá lớn.", HttpStatus.BAD_REQUEST),
    INVALID_FILE_TYPE("ERR_INVALID_FILE_TYPE", "Định dạng tệp không hợp lệ.", HttpStatus.BAD_REQUEST),
    FILE_LIMIT("ERR_FILE_LIMIT", "Vượt quá số lượng tệp cho phép.", HttpStatus.BAD_REQUEST),
    INVALID_EXISTING_FILE("ERR_INVALID_EXISTING_FILE", "Tệp không hợp lệ.", HttpStatus.BAD_REQUEST),
    INVALID_DOCUMENT_TYPE("ERR_INVALID_DOCUMENT_TYPE", "Loại tài liệu không hợp lệ.", HttpStatus.BAD_REQUEST),
    INVALID_UPLOAD_REQUEST("ERR_INVALID_UPLOAD_REQUEST", "Yêu cầu tải lên không hợp lệ.", HttpStatus.BAD_REQUEST),
    FILES_TYPES_SIZE_MISMATCH("ERR_FILES_TYPES_SIZE_MISMATCH", "Số lượng tệp và loại không khớp.", HttpStatus.BAD_REQUEST),
    UNSUPPORTED_FILE_TYPE("ERR_UNSUPPORTED_FILE_TYPE", "Loại tệp không được hỗ trợ.", HttpStatus.BAD_REQUEST),
    UPLOAD_FAILED("ERR_UPLOAD_FAILED", "Tải lên thất bại.", HttpStatus.BAD_REQUEST),

    // Network / Server
    NETWORK("ERR_NETWORK", "Lỗi kết nối mạng. Vui lòng kiểm tra lại.", HttpStatus.INTERNAL_SERVER_ERROR),
    TIMEOUT("ERR_TIMEOUT", "Kết nối quá hạn. Vui lòng thử lại.", HttpStatus.GATEWAY_TIMEOUT),
    TOO_MANY_REQUESTS("ERR_TOO_MANY_REQUESTS", "Gửi yêu cầu quá nhiều. Vui lòng đợi một lát.", HttpStatus.TOO_MANY_REQUESTS),
    BAD_GATEWAY("ERR_BAD_GATEWAY", "Lỗi cổng kết nối (Bad Gateway).", HttpStatus.BAD_GATEWAY),
    SERVICE_UNAVAILABLE("ERR_SERVICE_UNAVAILABLE", "Dịch vụ hiện không khả dụng.", HttpStatus.SERVICE_UNAVAILABLE),

    // Common
    VALIDATION("ERR_VALIDATION", "Dữ liệu không hợp lệ. Vui lòng kiểm tra lại.", HttpStatus.BAD_REQUEST),
    NOT_FOUND("ERR_NOT_FOUND", "Không tìm thấy dữ liệu.", HttpStatus.NOT_FOUND),
    CONFLICT("ERR_CONFLICT", "Xung đột dữ liệu. Vui lòng thử lại.", HttpStatus.CONFLICT),
    INTERNAL("ERR_INTERNAL", "Lỗi hệ thống. Vui lòng thử lại sau.", HttpStatus.INTERNAL_SERVER_ERROR),
    METHOD_NOT_ALLOWED("ERR_METHOD_NOT_ALLOWED", "Phương thức không được hỗ trợ.", HttpStatus.METHOD_NOT_ALLOWED),
    UNSUPPORTED_MEDIA_TYPE("ERR_UNSUPPORTED_MEDIA_TYPE", "Định dạng phương tiện không được hỗ trợ.", HttpStatus.UNSUPPORTED_MEDIA_TYPE);

    private final String code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(String code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

}