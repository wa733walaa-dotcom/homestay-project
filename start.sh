#!/bin/bash
set -e

echo "================================================"
echo "   Homestay Project - Auto Start Script"
echo "================================================"

# ── 1. Build Frontend ──────────────────────────────
echo ""
echo "[1/3] Building frontend (Vue.js)..."
cd frontend
npm install
npm run build
cd ..
echo "  Frontend build done!"

# ── 2. Prepare Database ────────────────────────────
echo ""
echo "[2/3] Checking database..."
mkdir -p data

if [ ! -f "data/homestay.db" ]; then
  if [ -f "homestay_database_export.db" ]; then
    cp homestay_database_export.db data/homestay.db
    echo "  Database copied from homestay_database_export.db"
  else
    echo "  WARNING: No database file found!"
    echo "  Please add homestay.db to the data/ folder manually."
  fi
else
  echo "  Database found at data/homestay.db"
fi

# ── 3. Start Backend ───────────────────────────────
echo ""
echo "[3/3] Starting Spring Boot backend on port 8888..."
echo "  Once started, open: http://localhost:8888"
echo ""
cd backend-spring
mvn -q spring-boot:run
