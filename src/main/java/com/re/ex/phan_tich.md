Trong kịch bản người dùng A thêm 5 sản phẩm X vào giỏ, sau đó người dùng B mua 3 sản phẩm X làm giảm tồn kho, rồi người dùng A cố gắng cập nhật số lượng lên 7, các điểm tiềm ẩn gây lỗi gồm:

ShoppingCartService không kiểm tra lại tồn kho mới trước khi cập nhật, dẫn đến số lượng trong giỏ vượt quá tồn kho thực tế.

Nếu không đồng bộ dữ liệu giữa ProductRepository và CartRepository, giỏ hàng có thể chứa thông tin sai lệch về giá hoặc số lượng.

Trường hợp sản phẩm bị xóa khỏi hệ thống nhưng vẫn tồn tại trong giỏ, việc cập nhật hoặc xóa có thể gây ngoại lệ NullPointer hoặc Optional.empty nếu không xử lý rõ ràng.

Trong môi trường đa người dùng, nếu không có cơ chế khóa hoặc kiểm soát giao dịch, việc cập nhật đồng thời có thể dẫn đến race condition, gây mất toàn vẹn dữ liệu.