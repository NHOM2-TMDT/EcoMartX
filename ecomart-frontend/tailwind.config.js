/** @type {import('tailwindcss').Config} */
export default {
  content: [
    './index.html',
    './src/**/*.{js,ts,jsx,tsx}',
  ],

  theme: {
    extend: {
      colors: {
        primary: {
          50:  '#F4FAF7', // Nền xanh gần trắng
          100: '#E8F5EE', // Xanh pastel rất nhẹ
          200: '#D2ECDF', // Pastel rõ hơn
          300: '#B5DEC9', // Sage/mint nhẹ
          400: '#8FC9AA', // Xanh dịu
          500: '#68B58B', // Xanh botanical
          600: '#4D9A73', // Xanh trung tính
          700: '#397B5A', // Xanh đậm
          800: '#285A43', // Xanh forest
          900: '#193D2E', // Xanh rất đậm
          950: '#10291F', // Deep botanical
        },

        autumn: {
          50:  '#FFFBF1',
          100: '#FFF4D6',
          200: '#FCE6AA',
          300: '#F7D47A',
          400: '#EFC05B',
          500: '#DFAE3D', // Maple gold - màu chủ đạo của nút
          600: '#C89527',
          700: '#A8751F',
          800: '#80581C',
          900: '#5C3F16',
        },

        softdark: {
          DEFAULT: '#1F2924', // Main text
          muted: '#53615A',   // Secondary text
          light: '#7A8780',   // Placeholder / caption
        },

        surface: {
          DEFAULT: '#FFFFFF',
          soft: '#FAFCFA',
          green: '#F1F8F4',
          warm: '#FFFCF5',
        },

        border: {
          DEFAULT: '#DCE9E1',
          muted: '#EAF1ED',
          warm: '#F1E5C9',
        },
      },
      fontFamily: {
        sans: ['"Be Vietnam Pro"', 'system-ui', '-apple-system', 'sans-serif'],
      },
    },
  },

  plugins: [],
};