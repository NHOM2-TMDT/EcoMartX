import React, { useState } from 'react';
import { useNavigate, Link, useSearchParams } from 'react-router-dom';
import { LogIn, Lock, Mail, Eye, EyeOff, RefreshCw, Leaf, AlertCircle } from 'lucide-react';
import { authApi } from '../services/authApi';
import { useAuth } from '../providers/AuthProvider';
import { useToast } from '../context/ToastContext';
import OtpVerificationModal from '../components/auth/OtpVerificationModal';
import { AuthResponse, CustomAxiosError } from '../types';
import { loadFacebookScript } from '../services/socialAuth';

export const LoginPage: React.FC = () => {
  const [email, setEmail] = useState<string>('');
  const [password, setPassword] = useState<string>('');
  const [showPassword, setShowPassword] = useState<boolean>(false);
  const [isSubmitting, setIsSubmitting] = useState<boolean>(false);
  const [isSocialSubmitting, setIsSocialSubmitting] = useState<boolean>(false);
  const [showOtpModal, setShowOtpModal] = useState<boolean>(false);
  const [socialConfig, setSocialConfig] = useState<{ googleClientId?: string; facebookAppId?: string }>({});
  const [isPopupCallback, setIsPopupCallback] = useState<boolean>(() => {
    return !!(window.opener && window.location.hash && (window.location.hash.includes('id_token=') || window.location.hash.includes('access_token=')));
  });

  const processedTokenRef = React.useRef<string | null>(null);
  const isSocialSubmittingRef = React.useRef<boolean>(false);

  const { login } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const isAccountLocked = searchParams.get('reason') === 'locked';

  // Tự động nạp cấu hình Social Client IDs từ Backend
  React.useEffect(() => {
    authApi.getSocialConfig()
      .then((res) => {
        if (res.data) {
          setSocialConfig(res.data);
        }
      })
      .catch(() => {
        // Fallback im lặng nếu chưa lấy được cấu hình
      });
  }, []);

  // Xử lý gửi token lên Backend để xác thực đăng nhập (có guard chống duplicate request)
  const handleProcessSocialLogin = async (provider: 'GOOGLE' | 'FACEBOOK', token: string): Promise<void> => {
    if (!token || isSocialSubmittingRef.current || processedTokenRef.current === token) {
      return;
    }
    processedTokenRef.current = token;
    isSocialSubmittingRef.current = true;
    setIsSocialSubmitting(true);

    try {
      const apiRes = await authApi.socialLogin({
        provider,
        token,
      });
      const authData = apiRes.data;
      login(authData);
      showToast(`Chào mừng trở lại, ${authData.user.fullName}!`, 'success');
      if (authData.user.role === 'ADMIN') {
        navigate('/admin/users');
      } else if (authData.user.role === 'MANAGER') {
        navigate('/manager');
      } else {
        navigate('/');
      }
    } catch (err: unknown) {
      const customError = err as CustomAxiosError;
      showToast(customError.response?.data?.message || `Đăng nhập ${provider} thất bại.`, 'error');
    } finally {
      isSocialSubmittingRef.current = false;
      setIsSocialSubmitting(false);
    }
  };

  // Bắt token trả về từ Google hoặc Facebook Dialog (nếu đang ở trong cửa sổ Popup hoặc Redirect)
  React.useEffect(() => {
    const hash = window.location.hash;
    if (hash) {
      // Xóa ngay lập tức token khỏi URL để tránh việc re-render hoặc reload kích hoạt lại
      window.history.replaceState(null, '', window.location.pathname + window.location.search);

      const params = new URLSearchParams(hash.substring(1));
      const googleIdToken = params.get('id_token');
      const fbAccessToken = params.get('access_token');

      if (googleIdToken) {
        if (window.opener) {
          setIsPopupCallback(true);
          try {
            window.opener.postMessage(
              { type: 'GOOGLE_AUTH_SUCCESS', token: googleIdToken },
              window.location.origin
            );
          } catch (e) {
            console.error('Error posting GOOGLE_AUTH_SUCCESS to opener:', e);
          }
          window.close();
        } else {
          handleProcessSocialLogin('GOOGLE', googleIdToken);
        }
      } else if (fbAccessToken) {
        if (window.opener) {
          setIsPopupCallback(true);
          try {
            window.opener.postMessage(
              { type: 'FACEBOOK_AUTH_SUCCESS', token: fbAccessToken },
              window.location.origin
            );
          } catch (e) {
            console.error('Error posting FACEBOOK_AUTH_SUCCESS to opener:', e);
          }
          window.close();
        } else {
          handleProcessSocialLogin('FACEBOOK', fbAccessToken);
        }
      }
    }
  }, []);

  // Lắng nghe sự kiện đăng nhập thành công từ cửa sổ Popup
  React.useEffect(() => {
    const handleMessage = (event: MessageEvent) => {
      if (event.origin !== window.location.origin) return;
      if (event.data?.type === 'GOOGLE_AUTH_SUCCESS' && event.data.token) {
        if (processedTokenRef.current !== event.data.token) {
          handleProcessSocialLogin('GOOGLE', event.data.token);
        }
      }
      if (event.data?.type === 'FACEBOOK_AUTH_SUCCESS' && event.data.token) {
        if (processedTokenRef.current !== event.data.token) {
          handleProcessSocialLogin('FACEBOOK', event.data.token);
        }
      }
    };
    window.addEventListener('message', handleMessage);
    return () => window.removeEventListener('message', handleMessage);
  }, []);

  const handleGoogleLogin = (): void => {
    const clientId = socialConfig.googleClientId || import.meta.env.VITE_GOOGLE_CLIENT_ID;
    if (!clientId) {
      showToast(
        'Chưa cấu hình Google Client ID trên hệ thống (biến môi trường clientIdGoogle trên máy).',
        'warning'
      );
      return;
    }

    const redirectUri = window.location.origin + '/login';
    const nonce = Math.random().toString(36).substring(2, 15);
    const googleAuthUrl = `https://accounts.google.com/o/oauth2/v2/auth?client_id=${clientId}&redirect_uri=${encodeURIComponent(
      redirectUri
    )}&response_type=token%20id_token&scope=openid%20email%20profile&nonce=${nonce}`;

    const width = 550;
    const height = 650;
    const left = window.screenX + (window.outerWidth - width) / 2;
    const top = window.screenY + (window.outerHeight - height) / 2;

    const popup = window.open(
      googleAuthUrl,
      'GoogleLoginPopup',
      `width=${width},height=${height},left=${left},top=${top},scrollbars=yes`
    );

    if (!popup) {
      showToast('Trình duyệt đã chặn cửa sổ popup. Vui lòng cho phép popup để đăng nhập Google.', 'warning');
    }
  };

  const handleFacebookLogin = async (): Promise<void> => {
    const appId = socialConfig.facebookAppId || import.meta.env.VITE_FACEBOOK_APP_ID;
    if (!appId) {
      showToast(
        'Chưa cấu hình Facebook App ID trên hệ thống (biến môi trường clientIdFacebook trên máy).',
        'warning'
      );
      return;
    }

    try {
      setIsSocialSubmitting(true);
      await loadFacebookScript(appId);

      if (!window.FB) {
        throw new Error('Facebook SDK chưa sẵn sàng');
      }

      window.FB.login(
        (response) => {
          if (response.authResponse?.accessToken) {
            handleProcessSocialLogin('FACEBOOK', response.authResponse.accessToken);
          } else {
            setIsSocialSubmitting(false);
          }
        },
        { scope: 'email,public_profile' }
      );
    } catch (err) {
      setIsSocialSubmitting(false);
      showToast('Không thể kết nối Facebook SDK. Vui lòng thử lại.', 'error');
    }
  };

  const handleSubmit = async (e: React.FormEvent<HTMLFormElement>): Promise<void> => {
    e.preventDefault();

    if (!email.trim() || !password) {
      showToast('Vui lòng nhập đầy đủ Email và Mật khẩu', 'warning');
      return;
    }

    setIsSubmitting(true);

    try {
      const response = await authApi.login({
        email: email.trim(),
        password,
      });

      const authData = response.data;
      login(authData);
      showToast(`Chào mừng trở lại, ${authData.user.fullName}!`, 'success');

      if (authData.user.role === 'ADMIN') {
        navigate('/admin/users');
      } else if (authData.user.role === 'MANAGER') {
        navigate('/manager');
      } else {
        navigate('/');
      }
    } catch (error: unknown) {
      const customError = error as CustomAxiosError;
      const message = customError.response?.data?.message || '';
      const errorCode = customError.response?.data?.errorCode;

      // Xử lý trường hợp tài khoản bị khóa
      if (
        message.toLowerCase().includes('bị khóa') ||
        errorCode === 'ACCOUNT_LOCKED' ||
        customError.response?.status === 403
      ) {
        showToast(message || 'Tài khoản của bạn đã bị khóa.', 'error');
        return;
      }

      // Xử lý trường hợp tài khoản chưa được xác thực OTP
      if (
        message.toLowerCase().includes('chưa kích hoạt') ||
        message.toLowerCase().includes('chưa được xác thực') ||
        errorCode === 'ACCOUNT_NOT_ACTIVATED'
      ) {
        showToast('Tài khoản chưa kích hoạt. Vui lòng xác thực mã OTP!', 'warning');
        setShowOtpModal(true);
        return;
      }

      showToast(message || 'Email hoặc mật khẩu không chính xác.', 'error');
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleOtpSuccess = (authData: AuthResponse): void => {
    setShowOtpModal(false);
    login(authData);
    if (authData.user.role === 'ADMIN') {
      navigate('/admin/users');
    } else if (authData.user.role === 'MANAGER') {
      navigate('/manager');
    } else {
      navigate('/');
    }
  };

  if (isPopupCallback) {
    return (
      <div className="min-h-[60vh] flex flex-col items-center justify-center p-6 text-center">
        <div className="w-12 h-12 border-4 border-primary-600 border-t-transparent rounded-full animate-spin mb-4" />
        <h2 className="text-lg font-bold text-slate-800 mb-1">Đang hoàn tất đăng nhập...</h2>
        <p className="text-sm text-slate-500">Cửa sổ này sẽ tự động đóng sau giây lát.</p>
      </div>
    );
  }

  return (
    <div className="min-h-[80vh] flex items-center justify-center py-12 px-4 sm:px-6 lg:px-8">
      <div className="max-w-md w-full bg-white border border-gray-100 rounded-3xl p-8 shadow-xl space-y-6">
        {/* Header Branding EcoMart */}
        <div className="text-center space-y-2">
          <div className="w-14 h-14 bg-emerald-50 text-emerald-600 rounded-2xl flex items-center justify-center mx-auto shadow-sm">
            <Leaf className="w-7 h-7" />
          </div>
          <h1 className="text-2xl font-black text-slate-900 tracking-tight">
            Đăng Nhập EcoMart
          </h1>
          <p className="text-xs text-slate-500">
            Đăng nhập để mua sắm các sản phẩm xanh & bền vững
          </p>
        </div>

        {/* Cảnh báo tài khoản bị khóa */}
        {isAccountLocked && (
          <div className="flex items-start gap-3 p-4 bg-rose-50 border border-rose-200 rounded-2xl text-rose-700 text-xs font-medium">
            <AlertCircle className="w-5 h-5 flex-shrink-0 text-rose-600 mt-0.5" />
            <div>
              <p className="font-bold text-rose-800 text-sm">Tài khoản đã bị khóa</p>
              <p className="text-rose-600 mt-1 leading-relaxed">
                Tài khoản của bạn đã bị quản trị viên khóa để đảm bảo an toàn. Phiên đăng nhập đã kết thúc và mọi quyền đặt hàng, thanh toán đã tạm dừng. Vui lòng liên hệ bộ phận hỗ trợ nếu bạn cần giải đáp.
              </p>
            </div>
          </div>
        )}

        {/* Form Đăng nhập */}
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="space-y-1.5">
            <label className="text-xs font-bold text-slate-700">Email</label>
            <div className="relative">
              <Mail className="w-4 h-4 absolute left-3.5 top-3.5 text-slate-400" />
              <input
                type="email"
                required
                placeholder="name@example.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                disabled={isSubmitting}
                className="w-full pl-10 pr-4 py-2.5 bg-slate-50 border border-gray-200 rounded-xl text-sm focus:outline-none focus:border-emerald-500 focus:bg-white focus:ring-2 focus:ring-emerald-500/20 transition-all"
              />
            </div>
          </div>

          <div className="space-y-1.5">
            <div className="flex items-center justify-between">
              <label className="text-xs font-bold text-slate-700">Mật khẩu</label>
              <Link
                to="/forgot-password"
                className="text-xs font-semibold text-emerald-600 hover:text-emerald-700 hover:underline"
              >
                Quên mật khẩu?
              </Link>
            </div>
            <div className="relative">
              <Lock className="w-4 h-4 absolute left-3.5 top-3.5 text-slate-400" />
              <input
                type={showPassword ? 'text' : 'password'}
                required
                placeholder="••••••••"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                disabled={isSubmitting}
                className="w-full pl-10 pr-10 py-2.5 bg-slate-50 border border-gray-200 rounded-xl text-sm focus:outline-none focus:border-emerald-500 focus:bg-white focus:ring-2 focus:ring-emerald-500/20 transition-all"
              />
              <button
                type="button"
                onClick={() => setShowPassword(!showPassword)}
                className="absolute right-3.5 top-3 text-slate-400 hover:text-slate-600 transition-colors"
                aria-label={showPassword ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}
              >
                {showPassword ? (
                  <EyeOff className="w-4 h-4" />
                ) : (
                  <Eye className="w-4 h-4" />
                )}
              </button>
            </div>
          </div>

          <button
            type="submit"
            disabled={isSubmitting}
            className="w-full py-3.5 bg-emerald-600 hover:bg-emerald-700 text-white font-bold rounded-xl text-sm shadow-md hover:shadow-lg transition-all duration-200 disabled:opacity-50 flex items-center justify-center gap-2 cursor-pointer"
          >
            {isSubmitting ? (
              <>
                <RefreshCw className="w-4 h-4 animate-spin" />
                <span>Đang xử lý...</span>
              </>
            ) : (
              <>
                <LogIn className="w-4 h-4" />
                <span>Đăng Nhập</span>
              </>
            )}
          </button>
        </form>

        {/* Divider Hoặc */}
        <div className="relative flex py-1 items-center">
          <div className="flex-grow border-t border-slate-200"></div>
          <span className="flex-shrink mx-4 text-xs text-slate-400 font-medium uppercase tracking-wider">
            Hoặc tiếp tục với
          </span>
          <div className="flex-grow border-t border-slate-200"></div>
        </div>

        {/* Nút Đăng nhập Google & Facebook */}
        <div className="grid grid-cols-2 gap-3">
          <button
            type="button"
            onClick={handleGoogleLogin}
            disabled={isSocialSubmitting}
            className="w-full py-2.5 px-4 bg-white hover:bg-slate-50 border border-slate-200 rounded-xl text-xs font-bold text-slate-700 shadow-sm hover:shadow transition-all flex items-center justify-center gap-2 cursor-pointer disabled:opacity-50"
          >
            <svg className="w-4 h-4" viewBox="0 0 24 24">
              <path
                fill="#4285F4"
                d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"
              />
              <path
                fill="#34A853"
                d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
              />
              <path
                fill="#FBBC05"
                d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.06H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.94l2.85-2.22.81-.63z"
              />
              <path
                fill="#EA4335"
                d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.06l3.66 2.84c.87-2.6 3.3-4.52 6.16-4.52z"
              />
            </svg>
            <span>Google</span>
          </button>

          <button
            type="button"
            onClick={handleFacebookLogin}
            disabled={isSocialSubmitting}
            className="w-full py-2.5 px-4 bg-white hover:bg-slate-50 border border-slate-200 rounded-xl text-xs font-bold text-slate-700 shadow-sm hover:shadow transition-all flex items-center justify-center gap-2 cursor-pointer disabled:opacity-50"
          >
            <svg className="w-4 h-4" fill="#1877F2" viewBox="0 0 24 24">
              <path d="M24 12.073c0-6.627-5.373-12-12-12s-12 5.373-12 12c0 5.99 4.388 10.954 10.125 11.854v-8.385H7.078v-3.47 h3.047V9.43c0-3.007 1.792-4.669 4.533-4.669 1.312 0 2.686.235 2.686.235v2.953H15.83c-1.491 0-1.956.925-1.956 1.874v2.25h3.328l-0.532 3.47 h-2.796v8.385C19.612 23.027 24 18.062 24 12.073z" />
            </svg>
            <span>Facebook</span>
          </button>
        </div>

        {/* Footer chuyển trang đăng ký */}
        <div className="text-center text-xs text-slate-500 pt-2 border-t border-slate-100">
          Chưa có tài khoản?{' '}
          <Link
            to="/register"
            className="font-bold text-emerald-600 hover:text-emerald-700 hover:underline"
          >
            Đăng ký ngay
          </Link>
        </div>
      </div>

      {/* Modal xác thực OTP nếu tài khoản chưa kích hoạt */}
      <OtpVerificationModal
        isOpen={showOtpModal}
        email={email}
        onClose={() => setShowOtpModal(false)}
        onSuccess={handleOtpSuccess}
      />
    </div>
  );
};

export default LoginPage;
