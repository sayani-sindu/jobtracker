import axios from 'axios'

const api = axios.create({
    baseURL: import.meta.env.VITE_API_URL,
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem("token"); // or wherever you store JWT

  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

// Token missing or expired: clear the old session and send the user to log in.
// /auth calls are skipped so a wrong password still shows its own message.
api.interceptors.response.use(
  (response) => response,
  (error) => {
    const isAuthCall = error.config?.url?.startsWith("/auth/");
    if (error.response?.status === 401 && !isAuthCall) {
      localStorage.removeItem("token");
      localStorage.removeItem("user");
      window.location.assign("/login");
    }
    return Promise.reject(error);
  }
);


 

export default api;