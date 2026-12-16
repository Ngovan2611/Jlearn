import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faShieldHalved } from "@fortawesome/free-solid-svg-icons";

import Navbar from "../../components/layout/Navbar/Navbar";
import ChangePasswordForm from "../../components/auth/ChangePasswordForm/ChangePasswordForm";
import { useAuth } from "../../context/useAuth";

import "./ChangePassword.css";

/**
 * Trang đổi mật khẩu cho học viên đã đăng nhập.
 */
function ChangePassword() {
    const { user } = useAuth();

    return (
        <div className="change-password-page">
            <Navbar />

            <main className="change-password-container">
                <div className="change-password-header">
                    <span className="change-password-eyebrow">
                        <FontAwesomeIcon icon={faShieldHalved} />
                        BẢO MẬT TÀI KHOẢN
                    </span>
                    <h1>Đổi mật khẩu</h1>
                    <p>Cập nhật mật khẩu đăng nhập cho tài khoản JLearn của bạn.</p>
                </div>

                <ChangePasswordForm
                    backPath="/profile"
                    backLabel="Quay lại hồ sơ"
                    username={user?.username}
                />
            </main>
        </div>
    );
}

export default ChangePassword;
