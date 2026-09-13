# Omnix Static Website Publishing Proposal

## Executive Summary
This document proposes the architecture and implementation strategy for the **Omnix Static Website Publishing** feature. The primary goal is to empower collectors to effortlessly generate, publish, and host a modern, fast, and searchable static web showcase of their collection, trade lists, and wanted items—without monthly hosting fees, proprietary cloud lock-in, or exposure of private financial or location data.

By combining Omnix’s dynamic catalog schema with a structured **Markdown + Frontmatter** export pipeline and modern static site generators (SSGs) such as **Astro**, collectors achieve a decentralized, professional web presence with zero ongoing maintenance.

---

## 1. Motivation & Problem Statement

### The Problem with Existing Solutions
* **Centralized Platforms (Colnect, Numista, StampWorld):** Users must accept rigid, unchangeable layouts, pervasive advertising, third-party branding, and platform transaction fees. If the platform alters its policies or closes accounts, the collector’s public presence disappears.
* **General No-Code Tools (Notion, Airtable):** Public views often require expensive monthly subscriptions, have strict rate/traffic limits, and lack collector-specific aesthetics (image zoom, badge indicators, catalog cross-references).
* **Manual Web Development:** Building a custom web gallery requires HTML/CSS/JavaScript and backend database knowledge beyond the reach of most hobbyists.

### The Omnix Advantage
1. **100% Data Sovereignty:** The collector owns their domain, repository, and static files.
2. **Zero-Cost Hosting:** Static sites can be hosted completely free on **GitHub Pages**, **Cloudflare Pages**, or **Netlify**.
3. **Privacy First:** The publishing pipeline rigorously filters out private acquisition costs, home storage locations, and sensitive personal notes, exporting only public reference and trade metadata.
4. **Blazing Speed & SEO:** Pre-rendered HTML loads instantly on desktop and mobile, with full offline search capabilities via client-side indexing.

---

## 2. Architecture & Data Flow

The publishing architecture separates the **data extraction and privacy filtering** inside Omnix from the **presentation rendering and hosting** in the web ecosystem.

```mermaid
flowchart LR
    subgraph Omnix["Omnix Desktop / Mobile"]
        DB[("SQLite Database")] --> QueryEngine["Catalog Filter Query<br/>(e.g., Status = FOR_TRADE | WANTED)"]
        QueryEngine --> PrivacyFilter["Privacy & Sanitization Filter<br/>(Strips purchase prices & storage locations)"]
        PrivacyFilter --> Exporter["Markdown + Frontmatter Exporter<br/>(Plugin or Native QuickJS/Kotlin)"]
    end

    subgraph OutputFolder["Target Directory / Git Workspace"]
        Exporter --> MD["/content/items/*.md<br/>(YAML Frontmatter + Notes)"]
        Exporter --> Img["/public/images/*<br/>(Optimized WebP / JPEG Assets)"]
    end

    subgraph SSG["Static Site Generator (Astro / Starlight)"]
        MD --> BuildEngine["Astro Content Collections<br/>& Pagefind Search Indexer"]
        Img --> BuildEngine
        BuildEngine --> StaticDist["Static Output (/dist)<br/>(HTML, CSS, JS)"]
    end

    subgraph Hosting["Free Static Hosting"]
        StaticDist --> GitHub["GitHub Pages / Cloudflare Pages / Netlify"]
        GitHub --> PublicWeb["Public Web Gallery & Trade Showcase"]
    end
```

---

## 3. The Markdown Content Protocol

Each exported catalog item is serialized as a single `.md` file inside the SSG's content directory (e.g. `src/content/items/{item_id}.md`).

### 3.1 YAML Frontmatter Schema
The frontmatter encapsulates structured attributes derived from both core database columns and dynamic category schemas:

```yaml
---
id: "b2f67a80-33e1-482d-8e4a-95ef6219bce3"
title: "1840 1d Penny Black (Plate 1b)"
category: "Stamps"
country: "United Kingdom"
issue_year: 1840
issue_date: "1840-05-06"
face_value: "1d"
catalog_numbers:
  - system: "Stanley Gibbons"
    code: "SG 2"
  - system: "Scott"
    code: "1"
status: "FOR_TRADE"          # Options: "COLLECTION", "FOR_TRADE", "WANTED", "FOR_SALE"
condition: "Fine Used"
grade_code: "FU"
price_estimate: 150.00        # Optional public asking / catalog valuation (if configured)
images:
  primary: "/images/items/b2f67a80_primary.webp"
  alt: "/images/items/b2f67a80_back.webp"
tags:
  - "Line Engraved"
  - "Queen Victoria"
  - "Plate 1b"
custom_fields:
  cancellation: "Red Maltese Cross"
  watermark: "Small Crown"
  perforation: "Imperforate"
published_at: "2026-09-13T16:00:00Z"
---
Four clear, balanced margins. Crisp strike of the red Maltese Cross cancellation with no thins or creases.
```

### 3.2 Asset Management & Optimization
* High-resolution raw collection photos are compressed and optionally converted to **WebP** during export.
* Asset paths in Markdown reference relative public asset directories (e.g. `public/images/items/`).

---

## 4. Privacy & Sanitization Guardrails

A critical requirement of this feature is ensuring that high-value collection inventories do not accidentally leak sensitive real-world security information.

### Strict Redaction Rules
During export, the pipeline enforces an explicit whitelist filter:
1. **Stripped by Default:**
   * `purchase_price`, `purchase_date`, `purchase_from`
   * `storage_location_id`, `location_name`, album shelf/binder coordinates
   * `inventory_notes`, private provenance records
   * Certificate serial numbers (unless explicitly unmasked by the user)
2. **Exportable by Default:**
   * Catalog title, country, year, face value, denomination
   * Public condition grade and description
   * High-resolution item photos
   * Public description and historical notes
   * Trade status (`COLLECTION`, `FOR_TRADE`, `WANTED`, `FOR_SALE`)
   * Public asking price or trade equivalent (if entered in trade-specific fields)

---

## 5. The Static Site Generator: Why Astro?

While the Markdown export format is SSG-agnostic (working equally well with Hugo, Quartz, or Jekyll), **Astro** is the primary recommended framework:

1. **Content Collections with Type-Safe Schemas:**
   Astro uses [Zod](https://zod.dev/) schemas to validate Markdown frontmatter at compile time, guaranteeing that missing fields or malformed dates fail fast before publishing.
2. **Zero JavaScript by Default:**
   Pages are rendered to pure HTML and CSS. Even massive collections with thousands of items load instantly on mobile networks.
3. **Built-in Client-Side Search:**
   Can easily incorporate [Pagefind](https://pagefind.app/), providing instantaneous, fuzzy, offline client-side search across titles, catalog numbers, and tags without running a backend search server.
4. **Component Islands for Interactive Features:**
   Enables isolated interactive components (e.g., interactive high-resolution image zoom, light/dark mode toggling, and filtering by category or condition) using lightweight Preact, Vue, or Svelte components.
5. **Pre-configured Starter Template:**
   Omnix can provide an official GitHub template repo: `omnix-web-starter`. Users simply click **"Use this template"** on GitHub, connect it to Cloudflare Pages or GitHub Pages (free), and point Omnix’s exporter to the cloned directory.

---

## 6. Implementation Strategies

### Approach A: As an Omnix Local Plugin (Quick-to-Deploy, Fully Decoupled)
* Implemented as an Omnix `LOCAL_PLUGIN` (written in Node.js, Python, or utilizing the embedded QuickJS engine).
* **Workflow:**
  1. User selects items in the Table view or runs a query (e.g., `status = 'FOR_TRADE'`).
  2. User clicks **Bulk Actions -> Export to Web Showcase**.
  3. Omnix passes the items via `stdin` JSON to the plugin.
  4. The plugin writes Markdown files and copies images to the configured Astro project path.
  5. *Optional:* The plugin executes `git add . && git commit -m "Update collection" && git push` to automatically trigger a continuous deployment build on Cloudflare Pages or GitHub Actions!

### Approach B: As a First-Class Native Exporter in `shared`
* Implemented alongside `CsvExporter` and `JsonExporter` in `org.edranor.omnix.exporter`.
* Adds an **"Export Static Web Directory"** dialog directly in the desktop and mobile settings.
* Completely self-contained within the KMP codebase, utilizing Pebble or Kotlin kotlinx.serialization for frontmatter generation.

---

## 7. Phased Implementation Roadmap

### Phase 1: Core Markdown & Image Exporter
* Define the standardized `omnix-item` frontmatter schema.
* Implement the export engine (sanitization filter, frontmatter formatting, WebP image copy).
* Support exporting:
  * Single items.
  * Filtered queries (e.g., all `WANTED` or `FOR_TRADE` items).
  * Entire categories.

### Phase 2: Official `omnix-web-starter` Astro Theme
* Create an open-source, mobile-first Astro starter repository:
  * Grid / Gallery view with badge indicators (`FOR TRADE`, `WANTED`).
  * Instant Pagefind client-side search across tags, years, and catalog numbers.
  * Clean Item Detail view with high-resolution image pan and zoom.
  * Direct "Contact Collector about this Item" mailto / Formspree button.
* 1-click deploy buttons for Cloudflare Pages, Netlify, and GitHub Pages.

### Phase 3: Automated One-Click Publishing
* Integrate automatic Git commit/push support into the desktop client or plugin.
* Webhook trigger support: Omnix calls a deploy hook URL (e.g. Cloudflare deploy hook) after syncing Markdown files.

---

## 8. Summary of Benefits

| Feature | Legacy / Proprietary Approach | Omnix Static Web Publishing |
| :--- | :--- | :--- |
| **Hosting Cost** | $10–$30/month for web hosting or SaaS | **$0 / forever** (GitHub / Cloudflare Pages) |
| **Data Ownership** | Trapped in proprietary database | **Clean Markdown + YAML** on local disk and Git |
| **Privacy** | High risk of leaking home inventory | **Automated sanitization** of financial and location data |
| **Performance** | Sluggish dynamic database queries | **Sub-second static HTML** with offline client search |
| **Customization** | Locked templates | **Unlimited CSS/HTML/Astro theme freedom** |
