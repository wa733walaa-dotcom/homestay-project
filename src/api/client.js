import axios from "axios";

const client = axios.create({
  baseURL: "/api",
  // 401/403/404/500 still return JSON (code/message) for unified handling
  validateStatus: (status) =>
    (status >= 200 && status < 300) ||
    status === 400 ||
    status === 401 ||
    status === 403 ||
    status === 404 ||
    status === 500,
});

client.interceptors.request.use((config) => {
  const t = localStorage.getItem("token");
  if (t) config.headers.Authorization = `Bearer ${t}`;
  return config;
});

export default client;
