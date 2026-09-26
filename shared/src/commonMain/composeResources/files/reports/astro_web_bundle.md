---
id: "{{ item.id }}"
title: "{{ item.title | replace({'"': '\"'}) }}"
catalog_code: "{{ item.catalogCode }}"
category: "{{ item.categoryName }}"
country: "{{ item.countryName }}"
{% if item.faceValue is not empty %}
face_value: "{{ item.faceValue }}"
{% endif %}
{% if item.issueYear is not empty %}
issue_year: {{ item.issueYear }}
{% endif %}
status: "{{ item.status }}"
condition_name: "{{ item.conditionName }}"
condition_code: "{{ item.conditionCode }}"
quantity: {{ item.quantity }}
{% if item.imagePath is not empty %}
image: "{{ item.imagePath }}"
{% endif %}
{% if not parameters.redact_financials and item.currentValue is not null %}
current_value: {{ item.currentValue }}
{% endif %}
{% if not parameters.redact_financials and item.purchasePrice is not null %}
purchase_price: {{ item.purchasePrice }}
{% endif %}
---

# {{ item.title }}

- **Catalog Reference**: {{ item.catalogCode }}
- **Country / Issuer**: {{ item.countryName }}
- **Year of Issue**: {{ item.issueYear }}
{% if item.faceValue is not empty %}
- **Face Value**: {{ item.faceValue }}
{% endif %}
- **Condition**: {{ item.conditionName }} ({{ item.conditionCode }})
- **Status**: {{ item.status }}
{% if not parameters.redact_locations and item.locationName is not empty %}
- **Location**: {{ item.locationName }}
{% endif %}

{% if item.details is not empty %}
## Specifications & Details
{% for entry in item.details %}
- **{{ entry.key }}**: {{ entry.value }}
{% endfor %}
{% endif %}
