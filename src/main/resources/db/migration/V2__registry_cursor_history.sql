-- Writers serialize on registry_checkpoint. A hash index accepts long opaque cursors.
CREATE TABLE registry_seen_cursor (page_cursor text NOT NULL);
CREATE INDEX registry_seen_cursor_lookup ON registry_seen_cursor USING hash (page_cursor);

INSERT INTO registry_seen_cursor (page_cursor)
SELECT page_cursor FROM registry_checkpoint WHERE page_cursor IS NOT NULL;
