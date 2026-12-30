export default {
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: {
    // Keep these INSIDE extend: outside it they replace Tailwind's default colors,
    // and classes such as text-white or bg-red-50 silently stop working.
    extend: {
      colors: {
        primary: "#f8fafc",
        secondary: "#ffffff",
        accent: "#10b981",
        accentDark: "#059669",
        ink: "#0f172a",
        text: "#0f172a",
        muted: "#64748b",
        border: "#e2e8f0",
      },
    },
  },
  plugins: [],
}