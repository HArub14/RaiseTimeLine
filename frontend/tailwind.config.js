/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        primary: '#1d9bf0',
        'primary-hover': '#1a8cd8',
        danger: '#f4212e',
        'text-secondary': '#536471',
        border: '#eff3f4',
        'bg-secondary': '#f7f9f9',
      },
      fontFamily: {
        sans: ['-apple-system', 'BlinkMacSystemFont', 'Segoe UI', 'Hiragino Sans', 'sans-serif'],
      },
    },
  },
  plugins: [],
}
