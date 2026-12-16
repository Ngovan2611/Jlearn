import ChangePasswordForm from "../../../components/auth/ChangePasswordForm/ChangePasswordForm";
import { useAuth } from "../../../context/useAuth";

/**
 * Trang đổi mật khẩu trong bảng điều khiển quản trị viên.
 */
export default function AdminChangePasswordPage() {
    const { user } = useAuth();

    return (
        <div style={{ paddingTop: "8px" }}>
            <ChangePasswordForm
                backPath="/admin"
                backLabel="Quay lại tổng quan"
                username={user?.username}
            />
        </div>
    );
}
