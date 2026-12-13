# M9 Overview API Stage 1

- `GET /api/admin/overview`: dashboard summary, task-status chart, observation trend, sample-type chart, map regions and observation details.
- `GET /api/admin/overview/filters`: active organizations and work areas.
- `GET /api/admin/overview/species/{speciesId}/samples`: sample drill-down; optional `sampleType=IMAGE|AUDIO`.

All endpoints require existing M1 session authentication and SUPER_ADMIN. Dates use yyyy-MM-dd and default to the latest 30 days. Optional filters: orgId, areaId, bioType=ALL|ANIMAL|PLANT, page, pageSize.

Metric date semantics: species/task/sample counts use their own created_at; observations use observe_at. Logical-deleted records are excluded. Counts use distinct primary keys. This first-stage package has not been built against the user's local database and requires schema verification and live acceptance.
