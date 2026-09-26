# {{ report.name }}

Total items: {{ summary.totalItems }}

| Category | Catalog Ref | Title |
| :--- | :--- | :--- |
{% for item in items -%}
| {{ item.categoryName }} | {{ item.catalogCode }} | {{ item.title }} |
{% endfor %}
