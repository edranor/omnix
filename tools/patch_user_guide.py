import re

with open("USER_GUIDE.md", "r") as f:
    content = f.read()

# 1. Update Catalog Layer
content = content.replace(
    "1. **Catalog Layer:** The abstract definitions and rules. This represents the global, immutable knowledge base (e.g., `reference_item`, `country`, `category_schema`).",
    "1. **Catalog Layer:** The abstract definitions and rules. This represents the global master reference catalog (e.g., `reference_item`, `country`, `category_schema`). While acting as the foundation, users still retain full control to edit schemas and customize catalog data."
)

# 2. Update Presentation Layer (page_placement -> page_element)
content = content.replace(
    "3. **Presentation Layer:** The Album Engine. This manages the physical layouts for printing or viewing specific layouts (`printable_album`, `printable_page`, `page_placement`).",
    "3. **Presentation Layer:** The Album Engine. This manages the physical layouts for printing or viewing specific layouts (`printable_album`, `printable_page`, `page_element`)."
)

# 3. Update Summary
content = content.replace(
    "highly heterogeneous data types.",
    "highly heterogeneous data types. (Note: While item data uses flexible JSON, the category schemas themselves are strictly enforced to prevent runaway data pollution.)"
)

with open("USER_GUIDE.md", "w") as f:
    f.write(content)
