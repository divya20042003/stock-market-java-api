#!/bin/sh
set -e

if [ -n "$DATABASE_URL" ]; then
  echo "Checking cloud PostgreSQL schema..."
  TABLE_EXISTS=$(psql "$DATABASE_URL" -tAc "SELECT to_regclass('public.products');" 2>/dev/null || true)
  if [ -z "$TABLE_EXISTS" ] || [ "$TABLE_EXISTS" = "" ]; then
    if [ -f "/app/database/product_market_db_latest.sql" ]; then
      echo "Empty database detected. Seeding from database/product_market_db_latest.sql..."
      grep -vE '^\\(un)?restrict ' /app/database/product_market_db_latest.sql | psql "$DATABASE_URL"
      echo "Database seeded successfully."
    fi
  else
    echo "Existing tables found (public.products exists). Skipping initial seed."
  fi
fi

exec java -jar /app/app.jar
