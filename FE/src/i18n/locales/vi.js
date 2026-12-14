export default {
    common: {
        processing: 'Đang xử lý...',
        operationFailed: 'Thao tác thất bại',
        appUpdateReload: 'Phát hiện bản cập nhật ứng dụng mới, tự động tải lại...'
    },
    error: {
        // Backend ErrorCode mappings
        ERR_UNAUTHORIZED: 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.',
        ERR_FORBIDDEN: 'Bạn không có quyền thực hiện thao tác này.',
        ERR_NOT_FOUND: 'Không tìm thấy dữ liệu yêu cầu.',
        ERR_RESOURCE_NOT_FOUND: 'Tài nguyên yêu cầu không tồn tại.',
        ERR_DUPLICATE_RESOURCE: 'Dữ liệu đã tồn tại trong hệ thống.',
        ERR_RATE_LIMIT: 'Bạn đã thao tác quá nhanh hoặc gửi quá nhiều yêu cầu. Vui lòng đợi trong giây lát.',
        ERR_INVALID_ARGUMENT: 'Dữ liệu nhập vào không hợp lệ.',
        ERR_VAL_BAD_REQUEST: 'Dữ liệu nhập vào chưa đúng định dạng. Vui lòng kiểm tra lại.',
        ERR_VAL_INVALID_PARAMS: 'Dữ liệu nhập vào chưa đúng định dạng. Vui lòng kiểm tra lại.',
        ERR_WRONG_PASSWORD: 'Mật khẩu không chính xác. Vui lòng kiểm tra lại.',
        ERR_USER_NOT_FOUND: 'Tài khoản không tồn tại trong hệ thống.',
        ERR_JSON_PARSE: 'Dữ liệu gửi lên sai định dạng.',
        ERR_MISSING_PARAMETER: 'Thiếu tham số bắt buộc trong yêu cầu.',
        ERR_TYPE_MISMATCH: 'Kiểu dữ liệu tham số không hợp lệ.',
        ERR_METHOD_NOT_ALLOWED: 'Phương thức HTTP không được hỗ trợ.',
        ERR_BUSINESS_LOGIC: 'Yêu cầu không thể xử lý do vi phạm quy tắc nghiệp vụ.',
        ERR_EMAIL_PROCESSING: 'Không thể gửi email lúc này. Vui lòng thử lại sau.',
        ERR_EXCEL_PROCESSING: 'Không thể xử lý tệp Excel. Vui lòng kiểm tra định dạng tệp.',
        ERR_STORAGE_PROCESSING: 'Không thể lưu trữ hoặc truy xuất tệp vào lúc này.',
        ERR_SYSTEM_INTERNAL: 'Hệ thống máy chủ đang gặp sự cố. Vui lòng thử lại sau.',
        ERR_INTERNAL_SERVER: 'Lỗi máy chủ nội bộ. Vui lòng thử lại sau.',
        ERR_UNKNOWN: 'Đã xảy ra lỗi không xác định. Vui lòng thử lại sau.',

        // HTTP status fallbacks
        http: {
            400: 'Dữ liệu gửi lên không hợp lệ. Vui lòng kiểm tra lại.',
            401: 'Phiên đăng nhập đã hết hạn hoặc không hợp lệ. Vui lòng đăng nhập lại.',
            403: 'Bạn không có quyền thực hiện thao tác này.',
            404: 'Không tìm thấy dữ liệu yêu cầu hoặc tài nguyên đã bị xóa.',
            409: 'Dữ liệu đã tồn tại hoặc xảy ra xung đột trong hệ thống.',
            422: 'Dữ liệu không đúng định dạng. Vui lòng kiểm tra lại.',
            429: 'Hệ thống đang quá tải hoặc bạn đã gửi quá nhiều yêu cầu. Vui lòng thử lại sau ít phút.',
            500: 'Hệ thống máy chủ đang gặp sự cố. Vui lòng thử lại sau.',
            generic: 'Yêu cầu xử lý thất bại (Mã lỗi {status}). Vui lòng thử lại.'
        },

        // Network & Transport
        network: {
            offline: 'Không thể kết nối đến máy chủ. Vui lòng kiểm tra kết nối mạng của bạn.',
            timeout: 'Yêu cầu xử lý quá thời gian quy định. Vui lòng thử lại sau.',
            aborted: 'Yêu cầu đã bị ngắt kết nối. Vui lòng thử lại.'
        },

        // Auth technical patterns
        auth: {
            unauthorized: 'Vui lòng đăng nhập để tiếp tục.',
            badCredentials: 'Tài khoản hoặc mật khẩu không chính xác.',
            accountLocked: 'Tài khoản đã bị tạm khóa hoặc ngừng hoạt động.',
            invalidToken: 'Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.'
        }
    }
};
