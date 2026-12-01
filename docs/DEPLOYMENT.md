# 🚀 FitTrack Production Deployment Guide

This guide provides end-to-end instructions for deploying the **FitTrack** platform to production using free-tier cloud infrastructure:
- **Database**: PostgreSQL hosted on [Supabase](https://supabase.com/) via the Supavisor Session Pooler.
- **Backend API**: Spring Boot 3 Java 21 container deployed on [Render](https://render.com/).
- **Frontend SPA**: React 19 + Vite deployed on [Vercel](https://vercel.com/).
- **Availability Monitoring**: Free cron heartbeat via [Cron-job.org](https://cron-job.org/) or [UptimeRobot](https://uptimerobot.com/).

---

## 📋 Table of Contents
1. [Database Setup on Supabase](#1-database-setup-on-supabase)
   - [Direct Connection vs. Session Pooler (IPv4 Compatibility)](#why-direct-connection-fails-on-ipv4-networks)
   - [Session Mode vs. Transaction Mode](#session-mode-port-5432-vs-transaction-mode-port-6543)
   - [Obtaining Connection Parameters](#obtaining-connection-parameters)
2. [Environment Variables Reference](#2-environment-variables-reference)
3. [Backend Deployment on Render (Docker)](#3-backend-deployment-on-render-docker)
4. [Frontend Deployment on Vercel](#4-frontend-deployment-on-vercel)
5. [CORS Configuration (ALLOWED_ORIGINS)](#5-cors-configuration-allowed_origins)
6. [Keeping the Backend Awake (Uptime Monitor)](#6-keeping-the-backend-awake-uptime-monitor)
7. [Troubleshooting Common Issues](#7-troubleshooting-common-issues)
   - [Cold Start Delay](#issue-1-cold-start-delay-takes-50-60-seconds)
   - [CORS Errors](#issue-2-cors-errors-cross-origin-request-blocked)
   - [Database Connection Errors](#issue-3-database-connection-errors-psqlexception)
   - [Paused Supabase Project](#issue-4-supabase-project-paused-due-to-inactivity)

---

## 1. Database Setup on Supabase

### Why Direct Connection Fails on IPv4 Networks
Supabase projects resolve direct database connections (`db.<PROJECT-REF>.supabase.co:5432`) exclusively using **IPv6** addresses. 

However, many cloud container platforms (including **Render**, GitHub Actions, AWS free-tier instances, and many residential/cellular ISPs) operate within **IPv4-only** network routing. When an application on an IPv4-only host attempts to resolve a direct Supabase host, the DNS lookup fails with:
```text
java.net.UnknownHostException: db.<PROJECT-REF>.supabase.co
```
or times out waiting to establish a socket.

To guarantee universal compatibility across IPv4 and dual-stack networks, **Supabase provides Supavisor Connection Pooling**. The pooler endpoints (`aws-0-<REGION>.pooler.supabase.com`) resolve to IPv4 addresses, enabling seamless connections from Render containers.

### Session Mode (Port 5432) vs. Transaction Mode (Port 6543)
Supabase offers two pooling modes:
- **Transaction Mode (Port `6543`)**: Allocates a database connection only for the lifespan of a single transaction. While efficient for serverless functions, it **breaks prepared statements, temporary tables, and cursor operations** used by Hibernate/Spring Data JPA unless `prepareThreshold=0` is explicitly set.
- **Session Mode (Port `5432`)**: Allocates a connection for the duration of a client session, functioning identically to a standard PostgreSQL server connection. It fully supports **prepared statements, advisory locks, sequence generators, and Spring `@Transactional` boundaries**.

> [!IMPORTANT]
> **FitTrack requires Session Mode on Port `5432`**. Combined with our configured in-app **HikariCP connection pool** (capped at 5 connections), Session Mode provides optimal performance without exceeding Supabase pool limits.

### Step-by-Step Supabase Setup

1. **Create an Account & Project**:
   - Navigate to [supabase.com](https://supabase.com/) and sign in.
   - Click **New Project**.
   - Choose an organization, enter a **Project Name** (e.g. `fittrack-db`), and select a **Database Password** (store this in a password manager).
   - Select the **Region** closest to your planned Render backend deployment (e.g., `East US (North Virginia)`).
   - Click **Create new project** and wait 1–2 minutes for provisioning.

2. **Retrieve Session Pooler Connection Details**:
   - In the Supabase Dashboard sidebar, click the **Settings (gear icon)** $\rightarrow$ **Database**.
   - Scroll down to the **Connection Pooling** or **Connection String** section.
   - Select the **Connection string** tab, choose **URI** or **JDBC**, and select **Session Mode** (Port `5432`).
   - Your connection string will look like:
     ```text
     jdbc:postgresql://aws-0-<REGION>.pooler.supabase.com:5432/postgres?user=postgres.<PROJECT-REF>&password=[YOUR-PASSWORD]&sslmode=require
     ```
   - Note down the three components:
     - **JDBC URL**: `jdbc:postgresql://aws-0-<REGION>.pooler.supabase.com:5432/postgres?sslmode=require`
     - **Username**: `postgres.<PROJECT-REF>`
     - **Password**: Your chosen database password

---

## 2. Environment Variables Reference

The following table documents all environment variables used by the backend and frontend. Placeholders must be replaced with real configuration values in your hosting dashboards.

| Variable Name | Component | Required | Purpose | Placeholder Example | Where to Set It |
|---|---|---|---|---|---|
| `SPRING_DATASOURCE_URL` | Backend | **Yes** | JDBC connection string pointing to Supabase Session Pooler | `jdbc:postgresql://aws-0-us-east-1.pooler.supabase.com:5432/postgres?sslmode=require` | Render Environment Variables / Local `.env` |
| `SPRING_DATASOURCE_USERNAME` | Backend | **Yes** | Database username (pooler format includes project reference) | `postgres.abcdefghijklmnopqrst` | Render Environment Variables / Local `.env` |
| `SPRING_DATASOURCE_PASSWORD` | Backend | **Yes** | Database password set in Supabase | `SuperSecureDbPassword123!` | Render Environment Variables / Local `.env` |
| `JWT_SECRET` | Backend | **Yes** | HMAC-SHA signing secret for JWT tokens ($\ge 256$ bits / 64 hex characters) | `404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970` | Render Environment Variables / Local `.env` |
| `ALLOWED_ORIGINS` | Backend | **Yes** | Comma-separated list of allowed frontend origins for CORS (no trailing slashes) | `http://localhost:5173,https://fittrack-app.vercel.app` | Render Environment Variables / Local `.env` |
| `PORT` | Backend | No | HTTP port the Spring Boot server listens on (Render sets this automatically) | `8080` | Render Environment Variables |
| `HIKARI_MAX_POOL_SIZE` | Backend | No | Maximum number of pooled database connections (default: 5) | `5` | Render Environment Variables |
| `HIKARI_MIN_IDLE` | Backend | No | Minimum idle database connections kept warm (default: 2) | `2` | Render Environment Variables |
| `HIKARI_CONNECTION_TIMEOUT`| Backend | No | Max wait time in ms before connection acquisition timeout (default: 30000) | `30000` | Render Environment Variables |
| `HIKARI_MAX_LIFETIME` | Backend | No | Connection maximum lifetime in ms before recycling (default: 1200000) | `1200000` | Render Environment Variables |
| `VITE_API_URL` | Frontend | **Yes** | Public URL of the backend API (no trailing slash) | `https://fittrack-api.onrender.com` | Vercel Environment Variables / Local `.env` |
| `VITE_API_BASE_URL` | Frontend | No | Supported alias for `VITE_API_URL` | `https://fittrack-api.onrender.com` | Vercel Environment Variables / Local `.env` |

---

## 3. Backend Deployment on Render (Docker)

FitTrack provides a multi-stage `Dockerfile` in the `backend/` directory that compiles the Spring Boot application using Maven on Eclipse Temurin JDK 21 and runs it on a lightweight JRE 21 base image.

### Step-by-Step Instructions:

1. **Sign Up / Log In to Render**:
   - Navigate to [render.com](https://render.com/) and authenticate with your GitHub account.

2. **Create New Web Service**:
   - In the Render Dashboard, click **New +** $\rightarrow$ **Web Service**.
   - Connect your GitHub repository (`fittrack`).

3. **Configure Service Settings**:
   - **Name**: `fittrack-api` (or a name of your choice).
   - **Region**: Choose the region closest to your Supabase project (e.g., `Ohio (US East)` or `Oregon (US West)`).
   - **Root Directory**: `backend` *(CRITICAL: tells Render to build inside the backend folder)*.
   - **Runtime**: `Docker` *(Render will automatically detect `backend/Dockerfile`)*.
   - **Instance Type**: `Free` (0.1 CPU, 512 MB RAM).

4. **Configure Health Check**:
   - Click **Advanced**.
   - In **Health Check Path**, enter: `/api/health`.
   - Render will probe this unauthenticated endpoint before routing traffic to new deploys.

5. **Set Environment Variables**:
   In the **Environment Variables** section, add the following keys:

   ```bash
   SPRING_DATASOURCE_URL=jdbc:postgresql://aws-0-<REGION>.pooler.supabase.com:5432/postgres?sslmode=require
   SPRING_DATASOURCE_USERNAME=postgres.<PROJECT-REF>
   SPRING_DATASOURCE_PASSWORD=[YOUR-SUPABASE-PASSWORD]
   JWT_SECRET=[GENERATE-OR-PASTE-64-CHAR-HEX-KEY]
   ALLOWED_ORIGINS=http://localhost:5173,https://your-frontend.vercel.app
   ```

   *(Note: You can generate a secure 64-character hex key with `openssl rand -hex 32` in your local terminal).*

6. **Deploy**:
   - Click **Create Web Service**.
   - Render will build the Docker image, run the container, verify `/api/health`, and assign you a public URL (e.g., `https://fittrack-api.onrender.com`).
   - Copy this URL for the frontend setup.

---

## 4. Frontend Deployment on Vercel

The frontend is a single-page React 19 application bundled with Vite and Tailwind CSS. Single-page application route rewrites are configured in `frontend/vercel.json`.

### Step-by-Step Instructions:

1. **Sign Up / Log In to Vercel**:
   - Navigate to [vercel.com](https://vercel.com/) and authenticate with your GitHub account.

2. **Import Repository**:
   - In the Vercel Dashboard, click **Add New...** $\rightarrow$ **Project**.
   - Find and click **Import** next to your `fittrack` repository.

3. **Configure Project Settings**:
   - **Project Name**: `fittrack` (or your choice).
   - **Framework Preset**: `Vite` (automatically detected).
   - **Root Directory**: Click **Edit** and select `frontend`.
   - **Build and Output Settings**:
     - Build Command: `npm run build`
     - Output Directory: `dist`
     - Install Command: `npm install`

4. **Set Environment Variables**:
   - Expand the **Environment Variables** section.
   - Key: `VITE_API_URL`
   - Value: `https://fittrack-api.onrender.com` *(your Render backend URL without trailing slash)*.

5. **Deploy**:
   - Click **Deploy**.
   - Vercel will install dependencies, run `vite build`, and publish your app to a production URL (e.g., `https://fittrack.vercel.app`).

---

## 5. CORS Configuration (`ALLOWED_ORIGINS`)

To prevent unauthorized cross-origin requests while enabling your Vercel frontend to communicate with your Render backend, configure the `ALLOWED_ORIGINS` variable on Render:

```bash
ALLOWED_ORIGINS=http://localhost:5173,https://fittrack.vercel.app
```

> [!WARNING]
> **Strict Origin Rules**:
> 1. **Do not include a trailing slash**: `https://fittrack.vercel.app` is valid; `https://fittrack.vercel.app/` will fail origin matching.
> 2. **Specify exact protocol**: Include `https://` (or `http://` for local development).
> 3. **Custom domains**: If you attach a custom domain in Vercel (e.g. `https://fittrack.com`), append it with a comma:
>    ```bash
>    ALLOWED_ORIGINS=http://localhost:5173,https://fittrack.vercel.app,https://fittrack.com
>    ```

Whenever you update `ALLOWED_ORIGINS` on Render, click **Save Changes**; Render will automatically trigger a zero-downtime rolling restart.

---

## 6. Keeping the Backend Awake (Uptime Monitor)

Render's free tier spins down web services after **15 minutes of inbound inactivity** to conserve cloud resources. The next incoming request will experience a **cold start delay of 45–60 seconds** while the container boots.

To eliminate cold starts for active demonstrations and portfolio presentations, set up a free automated heartbeat monitor:

### Option A: Using Cron-job.org (Recommended - 100% Free)
1. Sign up for a free account at [cron-job.org](https://cron-job.org/).
2. Click **Create cronjob**.
3. **Title**: `FitTrack Backend Heartbeat`
4. **URL**: `https://<YOUR-RENDER-SERVICE>.onrender.com/api/health`
5. **Execution Schedule**: Select **Every 10 minutes** or **Every 12 minutes** (must be shorter than Render's 15-minute idle limit).
6. **Request Method**: `GET`
7. Click **Create**. Cron-job.org will ping `/api/health` every 10 minutes, keeping your Spring Boot container in warm memory 24/7.

### Option B: Using UptimeRobot
1. Sign up for a free account at [uptimerobot.com](https://uptimerobot.com/).
2. Click **Add New Monitor**.
3. **Monitor Type**: `HTTP(s)`
4. **Friendly Name**: `FitTrack API Health`
5. **URL (or IP)**: `https://<YOUR-RENDER-SERVICE>.onrender.com/api/health`
6. **Monitoring Interval**: `5 minutes`
7. Click **Create Monitor**.

---

## 7. Troubleshooting Common Issues

### Issue 1: Cold Start Delay (Takes 50–60 Seconds)
- **Symptom**: The first request in the morning or after hours of inactivity takes 40–60 seconds to respond.
- **Cause**: Render puts free instances to sleep after 15 minutes of idle time. The application is spinning up JVM 21, bootstrapping the Spring context, and initializing the HikariCP pool.
- **Frontend Mitigation**: FitTrack's frontend includes a cold-start detector (`useWakeupNotice`) that detects requests exceeding 4 seconds and displays a friendly notice: *"Server is waking up, this can take up to a minute. Please hang tight!"* Requests have a safe 90-second timeout before giving up.
- **Solution**: Set up an uptime monitor pinging `/api/health` every 10–12 minutes as described in [Section 6](#6-keeping-the-backend-awake-uptime-monitor).

### Issue 2: CORS Errors (`Cross-Origin Request Blocked`)
- **Symptom**: Browser console displays `Cross-Origin Request Blocked: The Same Origin Policy disallows reading the remote resource...` or preflight `OPTIONS` requests fail with HTTP 403.
- **Checks & Fixes**:
  1. Inspect the request origin in the browser Network tab (e.g., `https://fittrack-test.vercel.app`).
  2. Open the Render Dashboard $\rightarrow$ your service $\rightarrow$ **Environment**.
  3. Verify `ALLOWED_ORIGINS` includes that exact origin:
     - No trailing slash (`/`).
     - Correct scheme (`https://`).
     - Case-matched domain.
  4. Save changes and wait for Render to redeploy the service.

### Issue 3: Database Connection Errors (`PSQLException`)
- **Symptom**: Backend logs show `Connection refused`, `UnknownHostException`, or `HikariPool-1 - Connection is not available, request timed out after 30000ms`.
- **Checks & Fixes**:
  1. **IPv4 Incompatibility**: Ensure `SPRING_DATASOURCE_URL` points to `aws-0-<REGION>.pooler.supabase.com:5432` (**Session Pooler**), NOT `db.<PROJECT-REF>.supabase.co:5432`.
  2. **Username Format**: For the pooler, the username must be `postgres.<PROJECT-REF>`, not plain `postgres`.
  3. **SSL Required**: The JDBC URL must include `?sslmode=require`.
  4. **Password Accuracy**: If your Supabase password contains special characters (like `@`, `:`, `/`), ensure it is entered verbatim without manual shell URL encoding in Render's environment variable input field.

### Issue 4: Supabase Project Paused Due to Inactivity
- **Symptom**: Backend logs report `FATAL: database "postgres" does not exist` or connection refused, even with correct pooler settings.
- **Cause**: Supabase automatically pauses free-tier databases after **7 days of zero queries**.
- **Fix**:
  1. Log in to the [Supabase Dashboard](https://supabase.com/).
  2. If your project is marked as **Paused**, click **Restore Project**.
  3. Restoration completes in approximately 1–2 minutes. Once active, restart the Render backend service.
