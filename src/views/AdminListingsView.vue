<script setup>
import { onMounted, ref, watch } from "vue";
import { useRouter } from "vue-router";
import client from "../api/client";

const router = useRouter();
const loading = ref(true);
const err = ref("");
const items = ref([]);
const total = ref(0);
const page = ref(1);
const pageSize = ref(15);
const filterCity = ref("");
const filterQ = ref("");
/** @type {import('vue').Ref<'' | 'all' | 'on' | 'off'>} */
const filterShelf = ref("all");

const editOpen = ref(false);
const editRow = ref(null);
const editForm = ref({});
const saveMsg = ref("");
const saving = ref(false);
const busyId = ref(null);

function normalizeApiError(data, status) {
  if (typeof data === "string") {
    if (data.includes("<!DOCTYPE") || data.includes("<html")) {
      return "Server returned HTML instead of JSON. Rebuild/start backend-spring and do not route /api to the SPA fallback.";
    }
    return data.slice(0, 120);
  }
  if (data && typeof data === "object") {
    if (data.message) return String(data.message);
    if (data.error) return String(data.error);
    if (data.code != null && data.code !== 0) return `Error code ${data.code}`;
  }
  if (status === 404) return "Endpoint missing or forbidden. Sign in as admin and ensure listing admin APIs are deployed.";
  return "Failed to load";
}

async function load() {
  err.value = "";
  loading.value = true;
  try {
    const params = { page: page.value, page_size: pageSize.value };
    const c = filterCity.value.trim();
    const q = filterQ.value.trim();
    if (c) params.city = c;
    if (q) params.q = q;
    if (filterShelf.value === "on") params.active = true;
    if (filterShelf.value === "off") params.active = false;
    const res = await client.get("/admin/listings", { params });
    const data = res.data;
    if (typeof data === "string" || (data && typeof data !== "object")) {
      err.value = normalizeApiError(data, res.status);
      items.value = [];
      total.value = 0;
      return;
    }
    if (data.code !== 0) {
      err.value = normalizeApiError(data, res.status);
      items.value = [];
      total.value = 0;
      return;
    }
    items.value = data.data?.items || [];
    total.value = data.data?.total ?? 0;
  } catch (e) {
    const st = e.response?.status;
    const d = e.response?.data;
    err.value = normalizeApiError(d, st) || "Cannot reach server";
    items.value = [];
  } finally {
    loading.value = false;
  }
}

function openEdit(row) {
  editRow.value = row;
  editForm.value = {
    name: row.name ?? "",
    price: row.price,
    city: row.city ?? "",
    neighbourhood: row.neighbourhood ?? "",
    district: row.district ?? "",
    room_type: row.room_type ?? "",
    property_type: row.property_type ?? "",
    accommodates: row.accommodates ?? "",
    bedrooms: row.bedrooms ?? "",
    minimum_nights: row.minimum_nights ?? "",
    maximum_nights: row.maximum_nights ?? "",
  };
  editOpen.value = true;
  saveMsg.value = "";
}

async function saveEdit() {
  if (!editRow.value) return;
  saveMsg.value = "";
  saving.value = true;
  try {
    const body = { ...editForm.value };
    if (body.accommodates === "" || body.accommodates == null) delete body.accommodates;
    else body.accommodates = Number(body.accommodates);
    if (body.bedrooms === "" || body.bedrooms == null) delete body.bedrooms;
    else body.bedrooms = Number(body.bedrooms);
    if (body.minimum_nights === "" || body.minimum_nights == null) delete body.minimum_nights;
    else body.minimum_nights = Number(body.minimum_nights);
    if (body.maximum_nights === "" || body.maximum_nights == null) delete body.maximum_nights;
    else body.maximum_nights = Number(body.maximum_nights);
    body.price = Number(body.price);
    const { data } = await client.put(`/admin/listings/${editRow.value.id}`, body);
    if (data.code !== 0) {
      saveMsg.value = data.message || "Save failed";
      return;
    }
    editOpen.value = false;
    await load();
  } catch {
    saveMsg.value = "Save request failed";
  } finally {
    saving.value = false;
  }
}

async function setShelf(row, online) {
  busyId.value = row.id;
  err.value = "";
  try {
    const path = online ? `/admin/listings/${row.id}/online` : `/admin/listings/${row.id}/offline`;
    const { data } = await client.post(path);
    if (data.code !== 0) {
      err.value = data.message || "Action failed";
      return;
    }
    await load();
  } catch {
    err.value = "Action failed";
  } finally {
    busyId.value = null;
  }
}

watch([page, pageSize], () => load());

onMounted(() => {
  if (localStorage.getItem("isAdmin") !== "1") {
    router.replace("/");
    return;
  }
  load();
});

function applyFilters() {
  page.value = 1;
  load();
}

const totalPages = () => Math.max(1, Math.ceil(total.value / pageSize.value));
</script>

<template>
  <div class="page page-wide">
    <header class="page-head">
      <h1>Listing admin</h1>
      <p class="muted">
        Edit listing fields and <strong>publish / unpublish</strong>. Unpublished listings are hidden and cannot be booked (existing bookings unchanged).
      </p>
    </header>

    <div class="toolbar card card-elevated">
      <div class="filters">
        <label class="f">
          <span>City</span>
          <input v-model="filterCity" type="text" placeholder="Optional" @keyup.enter="applyFilters" />
        </label>
        <label class="f">
          <span>Name</span>
          <input v-model="filterQ" type="text" placeholder="Search" @keyup.enter="applyFilters" />
        </label>
        <label class="f">
          <span>Status</span>
          <select v-model="filterShelf">
            <option value="all">All</option>
            <option value="on">Published</option>
            <option value="off">Unpublished</option>
          </select>
        </label>
        <button type="button" class="btn" @click="applyFilters">Apply</button>
      </div>
    </div>

    <p v-if="err" class="feedback">{{ err }}</p>
    <div v-if="loading" class="card muted">Loading…</div>
    <div v-else class="card card-elevated table-wrap">
      <table class="data-table">
        <thead>
          <tr>
            <th>ID</th>
            <th>Name</th>
            <th>City</th>
            <th>Price/night</th>
            <th>Room type</th>
            <th>Status</th>
            <th class="col-actions">Actions</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in items" :key="row.id">
            <td>{{ row.id }}</td>
            <td class="t-name">{{ row.name }}</td>
            <td>{{ row.city || "—" }}</td>
            <td>{{ row.price }}</td>
            <td class="muted small">{{ row.room_type || "—" }}</td>
            <td>
              <span class="pill" :class="row.active ? 'on' : 'off'">{{ row.active ? "Live" : "Off" }}</span>
            </td>
            <td class="actions">
              <button type="button" class="btn-link" @click="openEdit(row)">Edit</button>
              <button
                v-if="row.active"
                type="button"
                class="btn-link danger"
                :disabled="busyId === row.id"
                @click="setShelf(row, false)"
              >
                Unpublish
              </button>
              <button
                v-else
                type="button"
                class="btn-link ok"
                :disabled="busyId === row.id"
                @click="setShelf(row, true)"
              >
                Publish
              </button>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-if="!items.length && !loading" class="empty muted">No rows</div>
      <div class="pager">
        <span class="muted small">{{ total }} total</span>
        <button type="button" class="btn btn-sm ghost" :disabled="page <= 1" @click="page--">Prev</button>
        <span class="muted small">Page {{ page }} / {{ totalPages() }}</span>
        <button type="button" class="btn btn-sm ghost" :disabled="page >= totalPages()" @click="page++">Next</button>
      </div>
    </div>

    <teleport to="body">
      <div v-if="editOpen" class="modal-back" @click.self="editOpen = false">
        <div class="modal card card-elevated">
          <h2>Edit listing #{{ editRow?.id }}</h2>
          <p v-if="saveMsg" class="feedback">{{ saveMsg }}</p>
          <div class="grid-form">
            <label>Name <input v-model="editForm.name" type="text" /></label>
            <label>Price/night <input v-model.number="editForm.price" type="number" min="0" step="0.01" /></label>
            <label>City <input v-model="editForm.city" type="text" /></label>
            <label>Neighbourhood <input v-model="editForm.neighbourhood" type="text" /></label>
            <label>District <input v-model="editForm.district" type="text" /></label>
            <label>Room type <input v-model="editForm.room_type" type="text" /></label>
            <label>Property type <input v-model="editForm.property_type" type="text" /></label>
            <label>Guests <input v-model="editForm.accommodates" type="number" min="1" /></label>
            <label>Bedrooms <input v-model="editForm.bedrooms" type="number" min="0" step="0.5" /></label>
            <label>Min nights <input v-model="editForm.minimum_nights" type="number" min="1" /></label>
            <label>Max nights <input v-model="editForm.maximum_nights" type="number" min="1" /></label>
          </div>
          <div class="modal-actions">
            <button type="button" class="btn btn-ghost" @click="editOpen = false">Cancel</button>
            <button type="button" class="btn" :disabled="saving" @click="saveEdit">{{ saving ? "Saving…" : "Save" }}</button>
          </div>
        </div>
      </div>
    </teleport>
  </div>
</template>

<style scoped>
.page-head h1 {
  font-size: 1.65rem;
}
.toolbar {
  padding: 1rem 1.2rem;
  margin-bottom: 1rem;
}
.filters {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem 1rem;
  align-items: flex-end;
}
.f {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  font-size: 0.78rem;
  font-weight: 600;
  color: var(--text-muted);
}
.f input,
.f select {
  min-width: 140px;
  padding: 0.45rem 0.55rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  font-size: 0.9rem;
}
.feedback {
  background: #fef2f2;
  color: #b91c1c;
  padding: 0.6rem 0.75rem;
  border-radius: 10px;
  font-size: 0.9rem;
  margin-bottom: 1rem;
}
.table-wrap {
  padding: 0;
  overflow: auto;
}
.data-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 0.9rem;
}
.data-table th,
.data-table td {
  padding: 0.65rem 0.85rem;
  text-align: left;
  border-bottom: 1px solid var(--border);
}
.data-table th {
  background: var(--surface-2);
  font-weight: 700;
  font-size: 0.78rem;
  color: var(--text-muted);
}
.t-name {
  font-weight: 600;
  max-width: 220px;
}
.col-actions {
  min-width: 140px;
}
.actions {
  white-space: nowrap;
}
.btn-link {
  border: none;
  background: none;
  color: var(--primary);
  cursor: pointer;
  font-size: 0.85rem;
  margin-right: 0.65rem;
  padding: 0;
}
.btn-link:hover {
  text-decoration: underline;
}
.btn-link.danger {
  color: #b91c1c;
}
.btn-link.ok {
  color: #047857;
}
.pill {
  display: inline-block;
  font-size: 0.72rem;
  font-weight: 700;
  padding: 0.12rem 0.5rem;
  border-radius: 999px;
}
.pill.on {
  background: #d1fae5;
  color: #047857;
}
.pill.off {
  background: #fee2e2;
  color: #b91c1c;
}
.empty {
  padding: 1.5rem;
  text-align: center;
}
.pager {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.75rem;
  padding: 0.85rem 1rem;
  border-top: 1px solid var(--border);
}
.btn-sm {
  padding: 0.35rem 0.75rem;
  font-size: 0.82rem;
}
.btn.ghost {
  background: transparent;
  border: 1px solid var(--border);
  color: var(--text);
}

.modal-back {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.45);
  z-index: 200;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1rem;
}
.modal {
  width: min(520px, 100%);
  max-height: 90vh;
  overflow: auto;
  padding: 1.25rem 1.35rem 1.5rem;
}
.modal h2 {
  font-size: 1.15rem;
  margin: 0 0 1rem;
}
.grid-form {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.65rem 1rem;
}
.grid-form label {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  font-size: 0.78rem;
  font-weight: 600;
  color: var(--text-muted);
}
.grid-form input {
  padding: 0.45rem 0.55rem;
  border-radius: 8px;
  border: 1px solid var(--border);
}
.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 0.65rem;
  margin-top: 1.25rem;
}
.btn-ghost {
  background: transparent;
  border: 1px solid var(--border);
}
@media (max-width: 640px) {
  .grid-form {
    grid-template-columns: 1fr;
  }
}
</style>
