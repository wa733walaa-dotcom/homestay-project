<script setup>
import { ref } from "vue";
import { useRouter } from "vue-router";
import client from "../api/client";

const router = useRouter();
const username = ref("");
const password = ref("");
const msg = ref("");
const loading = ref(false);

async function submit() {
  msg.value = "";
  loading.value = true;
  try {
    const { data } = await client.post("/register", {
      username: username.value,
      password: password.value,
    });
    if (data.code !== 0) {
      msg.value = data.message || "Registration failed";
      return;
    }
    localStorage.setItem("token", data.data.token);
    localStorage.setItem("username", data.data.username);
    localStorage.setItem("isAdmin", data.data?.is_admin ? "1" : "0");
    window.dispatchEvent(new Event("hotel-auth-changed"));
    router.push("/");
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
      <div class="auth-side alt" aria-hidden="true" />
      <div class="auth-body">
        <h1>Create account</h1>
        <p class="muted sub">Register to browse rooms and place bookings</p>
        <div v-if="msg" class="alert" :class="{ ok: /success/i.test(msg) }">{{ msg }}</div>
        <form @submit.prevent="submit">
          <div class="field">
            <label>Username</label>
            <input v-model="username" autocomplete="username" required minlength="2" />
          </div>
          <div class="field">
            <label>Password (min. 6 characters)</label>
            <input v-model="password" type="password" autocomplete="new-password" required minlength="6" />
          </div>
          <button class="btn full" type="submit" :disabled="loading">{{ loading ? "Submitting…" : "Register" }}</button>
        </form>
        <p class="foot muted">
          Already have an account?
          <router-link to="/login">Sign in</router-link>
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
.auth-side.alt {
  background: linear-gradient(180deg, #ea580c, #c2410c);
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
.alert.ok {
  background: #ecfdf5;
  color: #047857;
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
