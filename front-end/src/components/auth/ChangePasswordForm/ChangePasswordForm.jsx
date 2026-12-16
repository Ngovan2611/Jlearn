import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import {
    faLock,
    faKey,
    faEye,
    faEyeSlash,
    faCircleCheck,
    faCircleExclamation,
    faSpinner,
    faArrowLeft,
    faShieldHalved,
} from "@fortawesome/free-solid-svg-icons";

import authService from "../../../services/authService";

import "./ChangePasswordForm.css";

const INITIAL_FORM_STATE = {
    oldPassword: "",
    newPassword: "",
    confirmPassword: "",
};

const PASSWORD_FIELDS = [
    {
        key: "oldPassword",
        label: "Mật khẩu hiện tại",
        placeholder: "Nhập mật khẩu hiện tại",
        autoComplete: "current-password",
        icon: faKey,
    },
    {
        key: "newPassword",
        label: "Mật khẩu mới",
        placeholder: "Nhập mật khẩu mới (tối thiểu 6 ký tự)",
        autoComplete: "new-password",
        icon: faLock,
    },
    {
        key: "confirmPassword",
        label: "Xác nhận mật khẩu mới",
        placeholder: "Nhập lại mật khẩu mới",
        autoComplete: "new-password",
        icon: faLock,
    },
];

/**
 * Kiểm tra dữ liệu hợp lệ trước khi gửi yêu cầu đổi mật khẩu.
 */
function validatePasswordForm(formData) {
    if (!formData.oldPassword) {
        return "Vui lòng nhập mật khẩu hiện tại.";
    }

    if (!formData.newPassword) {
        return "Vui lòng nhập mật khẩu mới.";
    }

    if (!formData.newPassword.trim()) {
        return "Mật khẩu mới không được chỉ chứa khoảng trắng.";
    }

    if (formData.newPassword.length < 6) {
        return "Mật khẩu mới phải có ít nhất 6 ký tự.";
    }

    if (formData.newPassword === formData.oldPassword) {
        return "Mật khẩu mới không được trùng với mật khẩu hiện tại.";
    }

    if (!formData.confirmPassword) {
        return "Vui lòng xác nhận mật khẩu mới.";
    }

    if (formData.newPassword !== formData.confirmPassword) {
        return "Mật khẩu xác nhận không khớp.";
    }

    return null;
}

/**
 * Form đổi mật khẩu dùng chung cho cả giao diện học viên và quản trị viên.
 */
function ChangePasswordForm({
    backPath = "/profile",
    backLabel = "Quay lại",
    username = "",
}) {
    const navigate = useNavigate();

    const [formData, setFormData] = useState(INITIAL_FORM_STATE);
    const [visibility, setVisibility] = useState({
        oldPassword: false,
        newPassword: false,
        confirmPassword: false,
    });
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");

    const handleChange = (event) => {
        const { name, value } = event.target;
        setFormData((prev) => ({
            ...prev,
            [name]: value,
        }));

        if (error) setError("");
        if (success) setSuccess("");
    };

    const toggleVisibility = (fieldKey) => {
        setVisibility((prev) => ({
            ...prev,
            [fieldKey]: !prev[fieldKey],
        }));
    };

    const handleSubmit = async (event) => {
        event.preventDefault();
        if (saving) return;

        setError("");
        setSuccess("");

        const validationError = validatePasswordForm(formData);
        if (validationError) {
            setError(validationError);
            return;
        }

        try {
            setSaving(true);
            const response = await authService.changePassword({
                oldPassword: formData.oldPassword,
                newPassword: formData.newPassword,
                confirmPassword: formData.confirmPassword,
            });

            setSuccess(response.data?.message || "Đổi mật khẩu thành công!");
            setFormData(INITIAL_FORM_STATE);
            setVisibility({
                oldPassword: false,
                newPassword: false,
                confirmPassword: false,
            });
        } catch (err) {
            console.error("Change password failed:", err);
            const message =
                err.response?.data?.message ||
                err.response?.data?.result?.message ||
                err.response?.data?.error ||
                "Không thể đổi mật khẩu. Vui lòng thử lại.";
            setError(message);
        } finally {
            setSaving(false);
        }
    };

    const rules = [
        {
            label: "Tối thiểu 6 ký tự",
            met: formData.newPassword.length >= 6 && Boolean(formData.newPassword.trim()),
        },
        {
            label: "Khác mật khẩu hiện tại",
            met:
                Boolean(formData.newPassword) &&
                Boolean(formData.oldPassword) &&
                formData.newPassword !== formData.oldPassword,
        },
        {
            label: "Xác nhận trùng khớp",
            met:
                Boolean(formData.confirmPassword) &&
                formData.newPassword === formData.confirmPassword,
        },
    ];

    return (
        <section className="cp-card">
            <div className="cp-card-header">
                <div className="cp-icon-badge">
                    <FontAwesomeIcon icon={faShieldHalved} />
                </div>
                <div className="cp-header-text">
                    <span>CÀI ĐẶT BẢO MẬT</span>
                    <h2>Thay đổi mật khẩu</h2>
                    <p>
                        {username
                            ? `Cập nhật mật khẩu cho tài khoản ${username}. Phiên đăng nhập ở các thiết bị khác sẽ được đăng xuất sau khi đổi.`
                            : "Sử dụng mật khẩu mạnh và khác với mật khẩu trước đây để bảo vệ tài khoản."}
                    </p>
                </div>
            </div>

            <div className="cp-card-body">
                {error && (
                    <div className="cp-alert cp-alert-error" role="alert">
                        <FontAwesomeIcon icon={faCircleExclamation} />
                        <span>{error}</span>
                    </div>
                )}

                {success && (
                    <div className="cp-alert cp-alert-success" role="status">
                        <FontAwesomeIcon icon={faCircleCheck} />
                        <span>{success}</span>
                    </div>
                )}

                <form className="cp-form" onSubmit={handleSubmit} noValidate>
                    {PASSWORD_FIELDS.map((field) => {
                        const isVisible = visibility[field.key];
                        return (
                            <div className="cp-field" key={field.key}>
                                <label htmlFor={field.key}>{field.label}</label>
                                <div className="cp-input-wrapper">
                                    <FontAwesomeIcon icon={field.icon} className="cp-input-icon" />
                                    <input
                                        id={field.key}
                                        name={field.key}
                                        type={isVisible ? "text" : "password"}
                                        value={formData[field.key]}
                                        onChange={handleChange}
                                        placeholder={field.placeholder}
                                        autoComplete={field.autoComplete}
                                        disabled={saving}
                                        required
                                    />
                                    <button
                                        type="button"
                                        className="cp-toggle-visibility"
                                        onClick={() => toggleVisibility(field.key)}
                                        disabled={saving}
                                        aria-label={isVisible ? `Ẩn ${field.label}` : `Hiện ${field.label}`}
                                        aria-pressed={isVisible}
                                    >
                                        <FontAwesomeIcon icon={isVisible ? faEyeSlash : faEye} />
                                    </button>
                                </div>
                            </div>
                        );
                    })}

                    <ul className="cp-rules" aria-label="Điều kiện mật khẩu mới">
                        {rules.map((rule) => (
                            <li key={rule.label} className={rule.met ? "met" : ""}>
                                <FontAwesomeIcon icon={faCircleCheck} />
                                <span>{rule.label}</span>
                            </li>
                        ))}
                    </ul>

                    <div className="cp-actions">
                        <button
                            type="button"
                            className="cp-btn cp-btn-secondary"
                            onClick={() => navigate(backPath)}
                            disabled={saving}
                        >
                            <FontAwesomeIcon icon={faArrowLeft} />
                            <span>{backLabel}</span>
                        </button>

                        <button
                            type="submit"
                            className="cp-btn cp-btn-primary"
                            disabled={saving}
                        >
                            {saving ? (
                                <>
                                    <FontAwesomeIcon icon={faSpinner} spin />
                                    <span>Đang cập nhật...</span>
                                </>
                            ) : (
                                <>
                                    <FontAwesomeIcon icon={faLock} />
                                    <span>Lưu mật khẩu mới</span>
                                </>
                            )}
                        </button>
                    </div>
                </form>
            </div>
        </section>
    );
}

export default ChangePasswordForm;
