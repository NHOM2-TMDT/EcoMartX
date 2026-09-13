import React, { useState } from 'react';
import { Mail, CheckCircle2, ArrowRight, Sparkles } from 'lucide-react';

export const NewsletterSection: React.FC = () => {
  const [email, setEmail] = useState('');
  const [isSubscribed, setIsSubscribed] = useState(false);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!email.trim() || !email.includes('@')) return;
    setIsSubscribed(true);
  };

  return (
    <section className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-primary-800 via-primary-900 to-slate-900 p-8 sm:p-12 text-white shadow-xl">
      <div className="relative z-10 max-w-2xl mx-auto text-center space-y-4">
        <div className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-emerald-500/20 text-emerald-300 text-xs font-bold border border-emerald-400/30">
          <Sparkles className="w-3.5 h-3.5" />
          Nhận Bản Tin Sống Xanh
        </div>

        <h2 className="text-2xl sm:text-3xl font-extrabold tracking-tight">
          Đăng Ký Nhận Cẩm Nang Sinh Thái & Ưu Đãi B2B/B2C
        </h2>

        <p className="text-xs sm:text-sm text-emerald-100/80 max-w-lg mx-auto leading-relaxed">
          Cập nhật sớm nhất các sản phẩm bao bì phân hủy sinh học, bài viết kiến thức giảm rác thải nhựa và các chương trình trợ giá đặc biệt.
        </p>

        {isSubscribed ? (
          <div className="inline-flex items-center gap-2 px-5 py-3 rounded-2xl bg-emerald-500/20 border border-emerald-400/40 text-emerald-300 font-bold text-sm">
            <CheckCircle2 className="w-5 h-5 text-emerald-400" />
            Cảm ơn bạn đã đăng ký! EcoMart sẽ gửi tin mới nhất vào hòm thư của bạn.
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="flex flex-col sm:flex-row gap-2.5 max-w-md mx-auto pt-2">
            <div className="relative flex-1">
              <Mail className="w-4 h-4 absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400" />
              <input
                type="email"
                required
                placeholder="Nhập email của bạn..."
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="w-full pl-10 pr-4 py-3 bg-white/10 border border-white/20 rounded-2xl text-xs sm:text-sm placeholder-white/50 text-white focus:outline-none focus:border-emerald-400 focus:bg-white/15 transition-all"
              />
            </div>
            <button
              type="submit"
              className="px-6 py-3 bg-emerald-500 hover:bg-emerald-600 active:scale-[0.98] text-white font-extrabold text-xs sm:text-sm rounded-2xl transition-all duration-200 flex items-center justify-center gap-2 shadow-lg shadow-emerald-900/30"
            >
              <span>Đăng Ký</span>
              <ArrowRight className="w-4 h-4" />
            </button>
          </form>
        )}
      </div>
    </section>
  );
};

export default NewsletterSection;
