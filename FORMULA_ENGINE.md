# Omnix Formula Engine

The Formula Engine allows you to create dynamically calculated fields across your catalog by using interpolation expressions like `${Field Name}`. The engine automatically maps your readable input variables directly into the internal SQL database model properties.

## Database Model Core Fields (`ReferenceItemModel`)

All items in the catalog are ultimately flattened into a single model called `ReferenceItemModel` before being sent to the UI. The model is composed of strictly-typed **core fields** (e.g. `issueDate`, `countryCode`) and a flexible `details` JSON payload containing any dynamic schema fields.

Here are the primary internal fields stored on the core model:

- `title`: The native title of the item.
- `categoryName`: Name of the category (e.g. "Coins").
- `categoryCode`: Internal code for the category.
- `countryName`: Full country name (e.g. "United States").
- `countryShortName`: Shortened country name (e.g. "USA").
- `countryCode`: The ISO code of the country.
- `issueYear`: Numeric year of issue.
- `issueDate`: Date string of issue.
- `faceValue`: The text representation of the face value.
- `denominationName`: The name of the denomination (e.g. "Dollars").
- `defaultCatalogFullName`: The full name of the primary catalog publisher.
- `defaultCatalogName`: The code/short name of the catalog publisher.
- `catalogCode`: The exact catalog reference code for the item.
- `sourceFullName`: The full name of the original data source (e.g. "Colnect").
- `sourceRef`: The item's unique identifier within its original data source.

## Formula Variable Aliases

To make formula creation intuitive, you do not need to memorize the internal model properties. Instead, the engine provides natural language aliases. When you wrap any of the following terms in `${...}`, they are automatically converted. The engine is **case-insensitive** and ignores underscores/spacing.

### Country
- `${Country}` or `${Country Name}` → `countryName`
- `${Country Short Name}` → `countryShortName`
- `${Country Code}` or `${Country ISO Code}` → `countryCode`

### Category
- `${Category}` or `${Category Name}` → `categoryName`
- `${Category Code}` → `categoryCode`

### Dates
- `${Issue Year}` or `${Year}` → `issueYear`
- `${Issue Date}` or `${Date}` or `${Issued}` → `issueDate`

### Values & Denominations
- `${Face Value}` → `faceValue`
- `${Denomination}` or `${Denomination Name}` → `denominationName`

### Catalogs & Publishers
- `${Publisher}` or `${Publisher Name}` → `defaultCatalogFullName`
- `${Publisher Code}` → `defaultCatalogName`
- `${Catalog Code}` or `${Catalog Ref}` or `${Catalog}` → `catalogCode`

### Sources
- `${Source}` or `${Source Name}` or `${Data Source}` → `sourceFullName`
- `${Source Ref}` → `sourceRef`

## Evaluating Formulas

When a schema defines a derived field, the formula is evaluated and the resulting string is materialized inside the `details` JSON payload on the item itself.

If the formula requests a field that does not map to a core property (for example, `${Color}`), the engine will look directly inside the item's `details` JSON payload to resolve the value natively.
