# Cabin component inventory

JSON-subset YAML generated from `tools/cabin_components_inventory.py`.

Do not edit by hand. Regenerate:

```bash
python3 tools/generate_cabin_components.py
```

See [docs/components/coverage.generated.md](../docs/components/coverage.generated.md)
and [ADR 0005](../docs/adr/0005-compose-first-kit-foundation.md).

## Catalog

The planning catalog (ADR 0007) is separate: `tools/cabin_catalog.py` is the
source, and `python3 tools/generate_cabin_catalog.py` writes the tables in
[docs/plan/components.md](../docs/plan/components.md) and
[cabin.catalog.json](cabin.catalog.json). Its "Today" status is computed from
the code. Inventory rows marked `handwritten=kit` have a hand-written
`compose.kit` composable, so no Compose scaffold is generated for them.
