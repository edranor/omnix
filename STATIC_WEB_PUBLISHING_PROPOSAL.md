# Omnix Static Website Publishing Proposal

> [!NOTE]
> **Implementation Status: Shipped / Complete**
> This proposal has been fully implemented and integrated as part of the **Templated Reporting System & Static Website Creator** (`feature/reports`), powered by `report_definition` (`execution_mode = DIRECTORY_BUNDLE`), `GenerateReportUseCase`, and pre-seeded via `BuiltInReports.ASTRO_HUGO_SSG_BUNDLE_MARKDOWN`.

## Executive Summary
This document proposes the architecture and implementation strategy for the **Omnix Static Website Publishing** feature. The primary goal is to empower collectors to effortlessly generate, publish, and host a modern, fast, and searchable static web showcase of their collection, trade lists, and wanted items—without monthly hosting fees, proprietary cloud lock-in, or exposure of private financial or location data.

By combining Omnix’s dynamic catalog schema and **Template Reporting Engine** (`report_definition` powered by `PebbleTemplateEngine`) with modern static site generators (SSGs) such as **Astro**, collectors achieve a decentralized, professional web presence with zero ongoing maintenance.

Rather than maintaining a separate, bespoke export subsystem, **Static Web Publishing is realized as a first-class batch execution mode of Omnix's unified Template Reporting Engine**.

---

## 1. Motivation & Problem Statement

### The Problem with Existing Solutions
* **Centralized Platforms (Colnect, Numista, StampWorld):** Users must accept rigid, unchangeable layouts, pervasive advertising, third-party branding, and platform transaction fees. If the platform alters its policies or closes accounts, the collector’s public presence disappears.
* **General No-Code Tools (Notion, Airtable):** Public views often require expensive monthly subscriptions, have strict rate/traffic limits, and lack collector-specific aesthetics (image zoom, badge indicators, catalog cross-references).
* **Manual Web Development:** Building a custom web gallery requires HTML/CSS/JavaScript and backend database knowledge beyond the reach of most hobbyists.

### The Omnix Advantage
1. **100% Data Sovereignty:** The collector owns their domain, repository, and static files.
2. **Zero-Cost Hosting:** Static sites can be hosted completely free on **GitHub Pages**, **Cloudflare Pages**, or **Netlify**.
3. **Privacy First:** Automated sanitization rigorously filters out private acquisition costs, home storage locations, and sensitive personal notes, exporting only public reference and trade metadata.
4. **Template-Driven Flexibility:** Leveraging Pebble templates, users are not locked into rigid schemas; they can customize frontmatter, add dynamic category attributes, or target alternative static site engines (Hugo, Quartz, Jekyll, Obsidian).
5. **Blazing Speed & SEO:** Pre-rendered HTML loads instantly on desktop and mobile, with full offline search capabilities via client-side indexing.

---

## 2. Architecture & Data Flow

The publishing architecture unifies data selection, privacy filtering, and template rendering within Omnix's **Template Reporting Engine**, outputting directly into an SSG project structure.

```mermaid
flowchart LR
    subgraph Omnix["Omnix Desktop / Mobile"]
        DB[("SQLite Database")] --> QueryEngine["Dataset Filter Query<br/>(e.g., Status = FOR_TRADE | WANTED)"]
        QueryEngine --> PrivacyFilter["Privacy & Sanitization Filter<br/>(Driven by parameters_schema)"]
        PrivacyFilter --> ReportEngine["Template Reporting Engine<br/>(report_definition + Pebble)"]
        ReportEngine --> ImageProc["Image Optimizer<br/>(WebP extraction & resizing)"]
    end

    subgraph OutputFolder["Target Directory (Astro / Git Workspace)"]
        ReportEngine --> MD["src/content/items/{id}.md<br/>(Pebble-rendered YAML + Notes)"]
        ImageProc --> Img["public/images/items/{hash}.webp"]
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

## 3. The Template-Driven Markdown Content Protocol

Instead of hardcoding frontmatter generation in Kotlin, each exported item is rendered via a **Report Definition** (`report_definition` with `output_format = 'MARKDOWN'`). This gives collectors total freedom to add or format fields.

### 3.1 Pebble Frontmatter Template
The system report definition `Astro Web Showcase` renders items using the following Pebble template:

```jinja
---
id: "{{ item.id }}"
title: "{{ item.title }}"
category: "{{ item.category_name }}"
{% if item.country_name %}
country: "{{ item.country_name }}"
{% endif %}
issue_year: {{ item.issue_year }}
{% if item.issue_date %}
issue_date: "{{ item.issue_date }}"
{% endif %}
face_value: "{{ item.face_value }}"
catalog_code: "{{ item.catalog_code }}"
status: "{{ item.status }}"
{% if not parameters.redact_conditions and item.condition_name %}
condition: "{{ item.condition_name }}"
grade_code: "{{ item.condition_code }}"
{% endif %}
{% if not parameters.redact_financials and item.current_value %}
price_estimate: {{ item.current_value }}
{% endif %}
{% if item.primary_image %}
images:
  primary: "/images/items/{{ item.primary_image }}.webp"
{% endif %}
tags:
{% for tag in item.tags %}
  - "{{ tag }}"
{% endfor %}
custom_fields:
{% for entry in item.custom_attributes %}
  {{ entry.key }}: "{{ entry.value }}"
{% endfor %}
published_at: "{{ report.generated_at }}"
---
{{ item.public_notes }}
```

### 3.2 Asset Management & Optimization
* High-resolution raw collection photos are compressed and converted to **WebP** during export.
* Asset paths in Markdown reference relative public asset directories (`public/images/items/`).

---

## 4. Privacy & Sanitization Guardrails

A critical requirement is ensuring that high-value collection inventories do not accidentally leak sensitive real-world security information.

### Declarative Sanitization via `parameters_schema`
Privacy toggles are declared directly in the report definition's `parameters_schema`:

```json
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "type": "object",
  "properties": {
    "redact_financials": {
      "type": "boolean",
      "default": true,
      "description": "Strip purchase prices, vendors, and cost breakdown"
    },
    "redact_locations": {
      "type": "boolean",
      "default": true,
      "description": "Strip storage locations, shelf identifiers, and vault names"
    },
    "redact_cert_numbers": {
      "type": "boolean",
      "default": true,
      "description": "Mask third-party grading certificate numbers"
    },
    "redact_private_notes": {
      "type": "boolean",
      "default": true,
      "description": "Exclude internal/admin remarks, keeping only public item description"
    }
  }
}
```

The `ReportExecutionEngine` enforces this sanitization on the context model *before* passing it to the Pebble template evaluator.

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
   Omnix provides an official GitHub template repo: `omnix-web-starter`. Users simply click **"Use this template"** on GitHub, connect it to Cloudflare Pages or GitHub Pages (free), and point Omnix’s report runner to the cloned directory.

---

## 6. Unified Architecture: Template Reporting as the Generator

Rather than introducing an isolated plugin system or writing a bespoke `StaticWebExporter`, Static Web Publishing leverages the core reporting pipeline:

1. **Execution Modes (`report_definition.execution_mode`)**:
   * `SINGLE_FILE`: Generates one output file (e.g. Valuation PDF, HTML Wantlist).
   * `DIRECTORY_BUNDLE`: Evaluates the template iteratively per item in the dataset, writing individual `{id}.md` files to `src/content/items/` and exporting images to `public/images/items/`.
2. **Dataset & Query Integration**:
   * Users can select items directly from the catalog table, run saved dataset queries (e.g., `status IN ('FOR_TRADE', 'WANTED')`), or export an entire collection category.
3. **No Code Redundancy**:
   * Uses the pre-existing `PebbleTemplateEngine` registered in Koin.
   * Shared caching, variable aliasing (snake_case accessors on `ReferenceItemModel`), and formatting helpers are shared across PDF reports, AlbumEasy scripts, and web publishing.

---

## 7. Phased Implementation Roadmap

### Phase 1: Reporting Engine Multi-File Bundle Support
* Add `DIRECTORY_BUNDLE` execution mode to the `ReportExecutionEngine`.
* Implement the image optimization and export pipeline (WebP conversion).
* Implement context sanitization driven by `parameters_schema`.

### Phase 2: Official System Report Definitions & Starter Theme
* Seed built-in system reports (`is_system = 1`):
  * **Astro Web Showcase** (Multi-file Markdown + Frontmatter + WebP images).
  * **Single-Page HTML Catalog** (Self-contained offline HTML showcase).
  * **Markdown Wantlist / Tradelist** (Single-document Markdown table).
* Publish the open-source `omnix-web-starter` Astro theme repository:
  * Grid / Gallery view with badge indicators (`FOR TRADE`, `WANTED`).
  * Instant Pagefind client-side search across tags, years, and catalog numbers.
  * Clean Item Detail view with high-resolution image pan and zoom.
  * Direct "Contact Collector about this Item" mailto / Formspree button.
  * 1-click deploy buttons for Cloudflare Pages, Netlify, and GitHub Pages.

### Phase 3: Automated One-Click Publishing & Deployment Hooks
* Integrate post-export action runners:
  * Git commit & push directly from desktop client.
  * Webhook trigger: Omnix calls a deploy hook URL (e.g. Cloudflare deploy hook) after syncing Markdown files.

---

## 8. Summary of Benefits

| Feature | Legacy / Proprietary Approach | Omnix Static Web Publishing via Template Reporting |
| :--- | :--- | :--- |
| **Hosting Cost** | $10–$30/month for web hosting or SaaS | **$0 / forever** (GitHub / Cloudflare Pages) |
| **Data Ownership** | Trapped in proprietary database | **Clean Markdown + YAML** on local disk and Git |
| **Privacy** | High risk of leaking home inventory | **Automated sanitization** of financial and location data |
| **Performance** | Sluggish dynamic database queries | **Sub-second static HTML** with offline client search |
| **Customization** | Locked templates | **Full Pebble template control**; target Astro, Hugo, or Quartz |
| **Architecture** | Bespoke exporter subsystem | **100% unified with Template Reporting engine** |
