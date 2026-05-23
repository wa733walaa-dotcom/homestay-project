<script setup>
import { ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import client from "../api/client";

const route = useRoute();
const router = useRouter();
const username = ref("");
const password = ref("");
const msg = ref("");
const loading = ref(false);

async function submit() {
  msg.value = "";
  loading.value = true;
  try {
    const { data } = await client.post("/login", {
      username: username.value,
      password: password.value,
    });
    if (data.code !== 0) {
      msg.value = data.message || "Sign-in failed";
      return;
    }
    localStorage.setItem("token", data.data.token);
    localStorage.setItem("username", data.data.username);
    localStorage.setItem("isAdmin", data.data?.is_admin ? "1" : "0");
    window.dispatchEvent(new Event("hotel-auth-changed"));
    const redir = typeof route.query.redirect === "string" ? route.query.redirect : "";
    router.push(redir && redir.startsWith("/") ? redir : "/");
  } catch {
    msg.value = "Cannot connect to server";
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div class="page page-narrow auth-wrap">
    <div class="auth-card card card-elevated">
      <div class="auth-side" aria-hidden="true" />
      <div class="auth-body">
        <h1>Welcome back</h1>
        <p class="muted sub">Sign in to book rooms and manage your account</p>
        <div v-if="msg" class="alert" role="alert">{{ msg }}</div>
        <form @submit.prevent="submit">
          <div class="field">
            <label>Username</label>
            <input v-model="username" autocomplete="username" required />
          </div>
          <div class="field">
            <label>Password</label>
            <input v-model="password" type="password" autocomplete="current-password" required />
          </div>
          <button class="btn full" type="submit" :disabled="loading">{{ loading ? "Signing in…" : "Sign in" }}</button>
        </form>
        <p class="foot muted">
          No account?
          <router-link to="/register">Register</router-link>
        </p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-wrap {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: calc(100vh - 200px);
  padding-top: 2rem;
  padding-bottom: 2rem;
}
.auth-card {
  display: grid;
  grid-template-columns: 6px 1fr;
  padding: 0;
  overflow: hidden;
  max-width: 420px;
  width: 100%;
}
.auth-side {
  background: linear-gradient(180deg, #0d9488, #0c4a6e);
}
.auth-body {
  padding: 1.75rem 1.5rem 1.5rem;
}
.auth-body h1 {
  font-size: 1.5rem;
  margin-bottom: 0.25rem;
}
.sub {
  margin: 0 0 1.25rem;
  font-size: 0.9rem;
}
.alert {
  background: #fef2f2;
  color: #b91c1c;
  padding: 0.6rem 0.75rem;
  border-radius: 10px;
  font-size: 0.9rem;
  margin-bottom: 1rem;
}
.full {
  width: 100%;
  margin-top: 0.25rem;
}
.foot {
  margin: 1.25rem 0 0;
  text-align: center;
  font-size: 0.9rem;
}
</style>
