import { createRouter, createWebHistory } from "vue-router";
import HomeView from "../views/HomeView.vue";

const routes = [
  { path: "/", name: "home", component: HomeView },
  { path: "/login", component: () => import("../views/LoginView.vue") },
  { path: "/register", component: () => import("../views/RegisterView.vue") },
  { path: "/listings", component: () => import("../views/ListingsView.vue") },
  { path: "/listings/:id", component: () => import("../views/DetailView.vue") },
  { path: "/recommend", redirect: "/" },
  { path: "/analysis", component: () => import("../views/AnalysisView.vue") },
  { path: "/admin/listings", component: () => import("../views/AdminListingsView.vue") },
  { path: "/cart", component: () => import("../views/CartView.vue") },
  { path: "/checkout", component: () => import("../views/CheckoutView.vue") },
  { path: "/payment", component: () => import("../views/PaymentView.vue") },
  { path: "/profile", component: () => import("../views/ProfileView.vue") },
];

const router = createRouter({ history: createWebHistory(), routes });

router.beforeEach((to) => {
  const needAuth = ["/cart", "/checkout", "/payment", "/profile"];
  if (needAuth.includes(to.path) && !localStorage.getItem("token")) {
    return { path: "/login", query: { redirect: to.fullPath } };
  }
  if (to.path.startsWith("/admin") && localStorage.getItem("isAdmin") !== "1") {
    return { path: "/" };
  }
  if (to.path === "/analysis" && localStorage.getItem("isAdmin") !== "1") {
    return { path: "/" };
  }
  return true;
});

export default router;
