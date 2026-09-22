/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.core.utils

/**
 * Built-in default template constant and helpers for AlbumEasy report generation.
 */
object BuiltInTemplates {
    const val DEFAULT_TEMPLATE_NAME = "default.jinja"

    val FACTORY_DEFAULT_TEMPLATE: String =
        """
        ALBUM_TITLE ("{{ page_set.name }}")
        ALBUM_AUTHOR ("Omnix")
        ALBUM_PAGES_SIZE ({{page_set.page_width}} {{page_set.page_height}})
        ALBUM_PAGES_MARGINS ({{page_set.left_margin}} {{page_set.right_margin}} {{page_set.top_margin}} {{page_set.bottom_margin}})
        ALBUM_PAGES_SPACING ({{ page_set.h_spacing }} {{ page_set.v_spacing }})

        {% for font in custom_fonts %}
        ALBUM_DEFINE_FONT ({{ font.alias }} "{{ font.name }}")
        {% endfor %}

        {% if page_set.header is not empty %}
        ALBUM_PAGES_HEADER ({{ page_set.header_font }} {{ page_set.header_fontsize }} C "{{ page_set.header }}")
        ALBUM_PAGES_HEADER_PAD (8)
        {% endif %}
        ALBUM_PAGES_BORDER (0.5 0.1 0.0 1.0)

        {% for page in pages %}
        PAGE_START
        ALBUM_PAGES_SIZE ({{ page.page_width }} {{ page.page_height }})
        ALBUM_PAGES_SPACING ({{ page.col_spacing }} {{ page.row_spacing }})

        {# Track if a row has been started to avoid premature ROW_START before Text Areas #}
        {% set row_started = false %}

        {% for element in page.elements %}
        {% if element.type == "ITEM" %}
        {% if not row_started %}
        ROW_START_FS ({{ page.font_family }} {{ page.font_size }} 0.25 {{ page.col_spacing }})
        {% set row_started = true %}
        {% endif %}
        {# Add mount margin to stamp #}
        STAMP_ADD ({{ element.width + (album.mount_border * 2) }} {{ element.height + (album.mount_border * 2) }} "{{element.face_value}}\n\n{{element.item.details['Colors']}}" "{{element.catalog_code}}" "" "{{element.issue_year}}")

        {% elseif element.type == "LINE_BREAK" %}
        {# Start a new row #}
        {% if element.text_alignment == "ES" %}
        ROW_START_ES ({{ page.font_family }} {{ page.font_size }} 0.25)
        {% elseif element.text_alignment == "LS" %}
        ROW_START_LS ({{ page.font_family }} {{ page.font_size }} 0.25 {{ page.col_spacing }})
        {% else %}
        ROW_START_FS ({{ page.font_family }} {{ page.font_size }} 0.25 {{ page.col_spacing }})
        {% endif %}
        {% set row_started = true %}

        {% elseif element.type == "SPACER" %}
        {% if not row_started %}
        ROW_START_FS ({{ page.font_family }} {{ page.font_size }} 0.25 {{ page.col_spacing }})
        {% set row_started = true %}
        {% endif %}
        {% if element.width < 0 %}
        {# Auto spacer: 0 width blank stamp allows ROW_START_ES to distribute space evenly #}
        STAMP_ADD_BLANK (0 0.1 "")
        {% else %}
        {# Add an invisible spacer stamp (no border/text) #}
        STAMP_ADD_BLANK ({{ element.width }} 0.1 "")
        {% endif %}

        {% elseif element.type == "VSPACER" or element.type == "VERTICAL_SPACER" %}
        {# Vertical spacer (mm) #}
        PAGE_VSPACE ({{ element.height }})
        {% set row_started = false %}

        {% elseif element.type == "TEXT" %}
        {% if element.text_alignment == "LEFT" %}
        PAGE_TEXT ({{ element.font_family }} {{ element.font_size }} "{{ element.text_content }}")
        {% elseif element.text_alignment == "RIGHT" %}
        PAGE_TEXT_RIGHT ({{ element.font_family }} {{ element.font_size }} "{{ element.text_content }}")
        {% else %}
        PAGE_TEXT_CENTRE ({{ element.font_family }} {{ element.font_size }} "{{ element.text_content }}")
        {% endif %}
        {% set row_started = false %}
        {% endif %}
        {% endfor %}

        {% endfor %}
        """.trimIndent()
}
