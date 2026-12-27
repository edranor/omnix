# Third-Party Licenses & Notices

Omnix uses third-party open-source libraries, builds upon community tools and standards, and bundles open-source font families in `shared/src/commonMain/composeResources/font/` for cross-platform UI rendering and in-process PDF album page generation. Software library notices, third-party attributions, and bundled font copyrights and full license texts are documented below.

## Third-Party Libraries & Software Notices

| Library / Project | Authors / Maintainers | Usage in Omnix | License |
|---|---|---|---|
| **Kotlin & Compose Multiplatform** (`kotlin`, `kotlinx-coroutines`, `kotlinx-serialization`, `org.jetbrains.compose.*`) | JetBrains s.r.o. | Core KMP language, coroutines, JSON serialization, and cross-platform UI | Apache License, Version 2.0 |
| **SQLDelight** (`app.cash.sqldelight:*`) | Cash App / Block, Inc. | Type-safe SQLite schema, views, migrations, and multiplatform drivers | Apache License, Version 2.0 |
| **Koin** (`io.insert-koin:*`) | Insert-Koin / Kotzilla | Multiplatform dependency injection | Apache License, Version 2.0 |
| **Apache PDFBox** (`org.apache.pdfbox:pdfbox`) | The Apache Software Foundation | Native in-process PDF album page compiler (`DirectPdfGenerator`) | Apache License, Version 2.0 |
| **QuickJS / `quickjs-kt`** (`io.github.dokar3:quickjs-kt`) | Fabrice Bellard & Charlie Gordon (QuickJS engine); dokar3 (`quickjs-kt` KMP bindings) | Embedded JavaScript runtime for Colnect, OCF, custom CSV/JSON importers, and exchange-rate parsers | MIT License (QuickJS) / Apache License, Version 2.0 (`quickjs-kt`) |
| **Ktor Client** (`io.ktor:ktor-client-*`) | JetBrains s.r.o. | Multiplatform HTTP client for sync, Vision AI, Storefront, and external lookups | Apache License, Version 2.0 |
| **ZXing** (`com.google.zxing:core`) | The ZXing Authors | QR code generation and barcode utilities | Apache License, Version 2.0 |
| **Multiplatform Settings** (`com.russhwolf:multiplatform-settings*`) | Russell Wolf | Cross-platform persisted preferences and settings | Apache License, Version 2.0 |
| **Kamel** (`media.kamel:kamel-image`) | Kamel Authors | Cross-platform asynchronous image loading | Apache License, Version 2.0 |
| **Reorderable** (`sh.calvin.reorderable:reorderable`) | Calvin Liang | Drag-and-drop list and image reordering in Compose | Apache License, Version 2.0 |
| **SLF4J** (`org.slf4j:slf4j-nop`) | QOS.ch | JVM logging facade binding for Desktop | MIT License |
| **SQLite JDBC** (`org.xerial:sqlite-jdbc`, via SQLDelight JVM driver) | Taro L. Saito / Xerial (bundling SQLite, Public Domain) | Desktop JVM SQLite database engine | Apache License, Version 2.0 |
| **AndroidX** (`androidx.core`, `androidx.appcompat`, `androidx.activity`, `androidx.lifecycle`) | The Android Open Source Project (Google) | Android lifecycle, activity, and Compose host integration | Apache License, Version 2.0 |

### Additional Third-Party Attributions

- **AlbumEasy** by **Bundu Technology Ltd.**: Inspired Omnix's digital album page layout syntax and optional `.txt` script export compatibility.
- **Colnect**: Community-driven collectibles catalog database whose user-exported CSV files and catalog pages can be imported into Omnix.

---

## Bundled Fonts Summary

| Font Family | Files | Copyright | License |
|---|---|---|---|
| **Caladea** | `caladea_*.ttf` | Copyright (c) 2013 Google Inc. (designed by Carolina Giovagnoli and Andrés Torresi, Huerta Tipográfica) | Apache License, Version 2.0 |
| **Carlito** | `carlito_*.ttf` | Copyright (c) 2013 Google Inc. (designed by Łukasz Dziedzic, tyPoland) | SIL Open Font License, Version 1.1 |
| **EB Garamond** | `ebgaramond_*.ttf` | Copyright (c) 2011–2019 The EB Garamond Project Authors (Georg Duffner, Octavio Pardo) | SIL Open Font License, Version 1.1 |
| **Liberation Fonts** (Sans, Serif, Mono) | `liberation_*.ttf` | Copyright (c) 2012–2024 Red Hat, Inc. / The Liberation Fonts Project Authors | SIL Open Font License, Version 1.1 |
| **TeX Gyre Bonum & Pagella** | `texgyre_bonum_*.otf`, `texgyre_pagella_*.otf` | Copyright (c) 2006–2018 B. Jackowski and J.M. Nowacki (on behalf of TeX Users Groups / GUST) | GUST Font License (GFL), Version 1.0 |

---

## SIL Open Font License, Version 1.1

Applies to: **Carlito**, **EB Garamond**, and **Liberation Fonts (Sans, Serif, Mono)**.

```text
SIL OPEN FONT LICENSE Version 1.1 - 26 February 2007
-----------------------------------------------------------

PREAMBLE
The goals of the Open Font License (OFL) are to stimulate worldwide
development of collaborative font projects, to support the font creation
efforts of academic and linguistic communities, and to provide a free and
open framework in which fonts may be shared and improved in partnership
with others.

The OFL allows the licensed fonts to be used, studied, modified and
redistributed freely as long as they are not sold by themselves. The
fonts, including any derivative works, can be bundled, embedded,
redistributed and/or sold with any software provided that any reserved
names are not used by derivative works. The fonts and derivatives,
however, cannot be released under any other type of license. The
requirement for fonts to remain under this license does not apply
to any document created using the fonts or their derivatives.

DEFINITIONS
"Font Software" refers to the set of files released by the Copyright
Holder(s) under this license and clearly marked as such. This may
include source files, build scripts and documentation.

"Reserved Font Name" refers to any names specified as such after the
copyright statement(s).

"Original Version" refers to the collection of Font Software components as
distributed by the Copyright Holder(s).

"Modified Version" refers to any derivative made by adding to, deleting,
or substituting -- in part or in whole -- any of the components of the
Original Version, by changing formats or by porting the Font Software to a
new environment.

"Author" refers to any designer, engineer, programmer, technical
writer or other person who contributed to the Font Software.

PERMISSION & CONDITIONS
Permission is hereby granted, free of charge, to any person obtaining
a copy of the Font Software, to use, study, copy, merge, embed, modify,
redistribute, and sell modified and unmodified copies of the Font
Software, subject to the following conditions:

1) Neither the Font Software nor any of its individual components,
in Original or Modified Versions, may be sold by itself.

2) Original or Modified Versions of the Font Software may be bundled,
redistributed and/or sold with any software, provided that each copy
contains the above copyright notice and this license. These can be
included either as stand-alone text files, human-readable headers or
in the appropriate machine-readable metadata fields within text or
binary files as long as those fields can be easily viewed by the user.

3) No Modified Version of the Font Software may use the Reserved Font
Name(s) unless explicit written permission is granted by the Copyright
Holder. This restriction only applies to the primary font name as
presented to the users.

4) The name(s) of the Copyright Holder(s) or the Author(s) of the Font
Software shall not be used to promote, endorse or advertise any
Modified Version, except to acknowledge the contribution(s) of the
Copyright Holder(s) and the Author(s) or with their explicit written
permission.

5) The Font Software, modified or unmodified, in part or in whole,
must be distributed entirely under this license, and must not be
distributed under any other license. The requirement for fonts to
remain under this license does not apply to any document created
using the Font Software.

TERMINATION
This license becomes null and void if any of the above conditions are
not met.

DISCLAIMER
THE FONT SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO ANY WARRANTIES OF
MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT
OF COPYRIGHT, PATENT, TRADEMARK, OR OTHER RIGHT. IN NO EVENT SHALL THE
COPYRIGHT HOLDER BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY,
INCLUDING ANY GENERAL, SPECIAL, INDIRECT, INCIDENTAL, OR CONSEQUENTIAL
DAMAGES, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING
FROM, OUT OF OR IN CONNECTION WITH THE USE OR INABILITY TO USE THE
FONT SOFTWARE OR FROM OTHER DEALINGS IN THE FONT SOFTWARE.
```

---

## Apache License, Version 2.0

Applies to: **Caladea** (`caladea_*.ttf`).

```text
                                 Apache License
                           Version 2.0, January 2004
                        http://www.apache.org/licenses/

   TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION

   1. Definitions.

      "License" shall mean the terms and conditions for use, reproduction,
      and distribution as defined by Sections 1 through 9 of this document.

      "Licensor" shall mean the copyright owner or entity authorized by
      the copyright owner that is granting the License.

      "Legal Entity" shall mean the union of the acting entity and all
      other entities that control, are controlled by, or are under common
      control with that entity. For the purposes of this definition,
      "control" means (i) the power, direct or indirect, to cause the
      direction or management of such entity, whether by contract or
      otherwise, or (ii) ownership of fifty percent (50%) or more of the
      outstanding shares, or (iii) beneficial ownership of such entity.

      "You" (or "Your") shall mean an individual or Legal Entity
      exercising permissions granted by this License.

      "Source" form shall mean the preferred form for making modifications,
      including but not limited to software source code, documentation
      source, and configuration files.

      "Object" form shall mean any form resulting from mechanical
      transformation or translation of a Source form, including but
      not limited to compiled object code, generated documentation,
      and conversions to other media types.

      "Work" shall mean the work of authorship, whether in Source or
      Object form, made available under the License, as indicated by a
      copyright notice that is included in or attached to the work
      (an example is provided in the Appendix below).

      "Derivative Works" shall mean any work, whether in Source or
      Object form, that is based on (or derived from) the Work and for
      which the editorial revisions, annotations, elaborations, or other
      modifications represent, as a whole, an original work of authorship.
      For the purposes of this License, Derivative Works shall not include
      works that remain separable from, or merely link (or bind by name) to
      the interfaces of, the Work and Derivative Works thereof.

      "Contribution" shall mean any work of authorship, including
      the original version of the Work and any modifications or additions
      to that Work or Derivative Works thereof, that is intentionally
      submitted to Licensor for inclusion in the Work by the copyright owner
      or by an individual or Legal Entity authorized to submit on behalf of
      the copyright owner. For the purposes of this License, "Contribution"
      means any form of electronic, verbal, or written communication sent
      to the Licensor or its representatives, including but not limited to
      communication on electronic mailing lists, source code control systems,
      and issue tracking systems that are managed by, or on behalf of, the
      Licensor for the purpose of discussing and improving the Work, but
      excluding communication that is conspicuously marked or otherwise
      designated in writing by the copyright owner as "Not a Contribution."

      "Contributor" shall mean Licensor and any individual or Legal Entity
      on behalf of whom a Contribution has been received by Licensor and
      subsequently incorporated into the Work.

   2. Grant of Copyright License. Subject to the terms and conditions of
      this License, each Contributor hereby grants to You a perpetual,
      worldwide, non-exclusive, no-charge, royalty-free, irrevocable
      copyright license to reproduce, prepare Derivative Works of,
      publicly display, publicly perform, sublicense, and distribute the
      Work and such Derivative Works in Source or Object form.

   3. Grant of Patent License. Subject to the terms and conditions of
      this License, each Contributor hereby grants to You a perpetual,
      worldwide, non-exclusive, no-charge, royalty-free, irrevocable
      (except as stated in this section) patent license to make, have made,
      use, offer to sell, sell, import, and otherwise transfer the Work,
      where such license applies only to those patent claims licensable
      by such Contributor that are necessarily infringed by their
      Contribution(s) alone or by combination of their Contribution(s)
      with the Work to which such Contribution(s) was submitted. If You
      institute patent litigation against any entity (including a
      cross-claim or counterclaim in a lawsuit) alleging that the Work
      or a Contribution incorporated within the Work constitutes direct
      or indirect patent infringement, then any patent licenses
      granted to You under this License for that Work shall terminate
      as of the date such litigation is filed.

   4. Redistribution. You may reproduce and distribute copies of the
      Work or Derivative Works thereof in any medium, with or without
      modifications, and in Source or Object form, provided that You
      meet the following conditions:

      (a) You must give any other recipients of the Work or
          Derivative Works a copy of this License; and

      (b) You must cause any modified files to carry prominent notices
          stating that You changed the files; and

      (c) You must retain, in the Source form of any Derivative Works
          that You distribute, all copyright, patent, trademark, and
          attribution notices from the Source form of the Work,
          excluding those notices that do not pertain to any part of
          the Derivative Works; and

      (d) If the Work includes a "NOTICE" text file as part of its
          distribution, then any Derivative Works that You distribute must
          include a readable copy of the attribution notices contained
          within such NOTICE file, excluding those notices that do not
          pertain to any part of the Derivative Works, in at least one
          of the following places: within a NOTICE text file distributed
          with the Work; within the Source form or documentation,
          if provided along with the Work; or, within a display generated
          by the Derivative Works, if and wherever such third-party
          notices normally appear. The contents of the NOTICE file
          are for informational purposes only and do not modify the
          License. You may add Your own attribution notices within
          Commercial or Derivative Works alongside or as an addendum
          to the NOTICE text file from the Work, provided that such
          additional attribution notices cannot be construed as modifying
          the License.

      You may add Your own copyright statement to Your modifications and
      may provide additional or different licensing terms and conditions
      for use, reproduction, or distribution of Your modifications, or
      for any such Derivative Works as a whole, provided Your use,
      reproduction, and distribution of the Work otherwise complies with
      the conditions stated in this License.

   5. Submission of Contributions. Unless You explicitly state otherwise,
      any Contribution intentionally submitted for inclusion in the Work
      by You to the Licensor shall be intentionally submitted under the terms
      and conditions of this License, without any additional terms or
      conditions. Notwithstanding the above, nothing herein shall supersede
      or modify the terms of any separate agreement you may have with
      Licensor regarding such Contributions.

   6. Trademarks. This License does not grant permission to use the trade
      names, trademarks, service names, or product names of the Licensor,
      except as required for reasonable and customary use in describing the
      origin of the Work and reproducing the content of the NOTICE file.

   7. Disclaimer of Warranty. Unless required by applicable law or
      agreed to in writing, Licensor provides the Work (and each
      Contributor provides its Contributions) on an "AS IS" BASIS,
      WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or
      implied, including, without limitation, any warranties or conditions
      of TITLE, NON-INFRINGEMENT, MERCHANTABILITY, or FITNESS FOR A
      PARTICULAR PURPOSE. You are solely responsible for determining the
      appropriateness of using or redistributing the Work and assume any
      risks associated with Your exercise of permissions under this License.

   8. Limitation of Liability. In no event and under no legal theory,
      whether in tort (including negligence), contract, or otherwise,
      unless required by applicable law (such as deliberate and grossly
      negligent acts) or agreed to in writing, shall any Contributor be
      liable to You for damages, including any direct, indirect, special,
      incidental, or consequential damages of any character arising as a
      result of this License or out of the use or inability to use the
      Work (including but not limited to damages for loss of goodwill,
      work stoppage, computer failure or malfunction, or any and all
      other commercial damages or losses), even if such Contributor
      has been advised of the possibility of such damages.

   9. Accepting Warranty or Liability. While redistributing the Work or
      Derivative Works thereof, You may choose to offer, and charge a fee
      for, acceptance of support, warranty, or indemnity obligations
      and/or other liability consistent with this License. However, in
      accepting such obligations, You may act only on Your own behalf
      and on Your sole responsibility, and not on behalf of any other
      Contributor, and only if You agree to indemnify, defend, and hold
      each Contributor harmless for any liability incurred by, or
      claims against, each Contributor by reason of your acceptance of
      any such warranty or indemnity.
```

---

## GUST Font License (GFL), Version 1.0

Applies to: **TeX Gyre Bonum** (`texgyre_bonum_*.otf`) and **TeX Gyre Pagella** (`texgyre_pagella_*.otf`).

The TeX Gyre font families are released under the **GUST Font License (GFL)**, which is legally identical to the LaTeX Project Public License (LPPL) version 1.3c or later, with the following clarifications:

- The fonts may be freely used, copied, modified, and distributed.
- If you modify any font file, you must rename the modified files and font names so they cannot be confused with the original TeX Gyre fonts.
- Full license text and canonical documentation: <https://www.gust.org.pl/projects/e-foundry/licenses/GUST-FONT-LICENSE.txt>
