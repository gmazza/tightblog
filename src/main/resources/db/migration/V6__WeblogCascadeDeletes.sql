-- Deleting a weblog cascades to all of its child tables

ALTER TABLE weblog_entry_tag
    DROP FOREIGN KEY wtag_weblog_id_fk,
    DROP FOREIGN KEY wtag_entry_id_fk;

ALTER TABLE weblog_entry_tag
    ADD CONSTRAINT wtag_weblog_id_fk
        FOREIGN KEY (weblog_id) REFERENCES weblog(id) ON DELETE CASCADE,
    ADD CONSTRAINT wtag_entry_id_fk
        FOREIGN KEY (weblog_entry_id) REFERENCES weblog_entry(id) ON DELETE CASCADE;

ALTER TABLE weblog_category DROP FOREIGN KEY wc_weblogid_fk;

ALTER TABLE weblog_category
    ADD CONSTRAINT wc_weblogid_fk
        FOREIGN KEY (weblog_id) REFERENCES weblog(id) ON DELETE CASCADE;

-- category cascade also needed, as MySQL may otherwise delete a weblog's categories
-- before its entries.  Application reassigns entries before deleting a category.
ALTER TABLE weblog_entry
    DROP FOREIGN KEY we_weblog_id_fk,
    DROP FOREIGN KEY we_category_id_fk;

ALTER TABLE weblog_entry
    ADD CONSTRAINT we_weblog_id_fk
        FOREIGN KEY (weblog_id) REFERENCES weblog(id) ON DELETE CASCADE,
    ADD CONSTRAINT we_category_id_fk
        FOREIGN KEY (category_id) REFERENCES weblog_category(id) ON DELETE CASCADE;

-- needed so entries with comments can be cascade-deleted
ALTER TABLE weblog_entry_comment DROP FOREIGN KEY wec_weblog_entry_id_fk;

ALTER TABLE weblog_entry_comment
    ADD CONSTRAINT wec_weblog_entry_id_fk
        FOREIGN KEY (weblog_entry_id) REFERENCES weblog_entry(id) ON DELETE CASCADE;

ALTER TABLE blogroll_link DROP FOREIGN KEY bl_weblogid_fk;

ALTER TABLE blogroll_link
    ADD CONSTRAINT bl_weblogid_fk
        FOREIGN KEY (weblog_id) REFERENCES weblog(id) ON DELETE CASCADE;

ALTER TABLE user_weblog_role DROP FOREIGN KEY uwr_weblogid_fk;

ALTER TABLE user_weblog_role
    ADD CONSTRAINT uwr_weblogid_fk
        FOREIGN KEY (weblog_id) REFERENCES weblog(id) ON DELETE CASCADE;

ALTER TABLE weblog_template DROP FOREIGN KEY wt_weblogid_fk;

ALTER TABLE weblog_template
    ADD CONSTRAINT wt_weblogid_fk
        FOREIGN KEY (weblog_id) REFERENCES weblog(id) ON DELETE CASCADE;

-- media files on disk still need to be removed by the application
ALTER TABLE media_directory DROP FOREIGN KEY md_weblog_id_fk;

ALTER TABLE media_directory
    ADD CONSTRAINT md_weblog_id_fk
        FOREIGN KEY (weblog_id) REFERENCES weblog(id) ON DELETE CASCADE;

ALTER TABLE media_file DROP FOREIGN KEY mf_directory_id_fk;

ALTER TABLE media_file
    ADD CONSTRAINT mf_directory_id_fk
        FOREIGN KEY (directory_id) REFERENCES media_directory(id) ON DELETE CASCADE;

ALTER TABLE weblogger_properties DROP FOREIGN KEY wp_weblogid_fk;

ALTER TABLE weblogger_properties
    ADD CONSTRAINT wp_weblogid_fk
        FOREIGN KEY (main_blog_id) REFERENCES weblog(id) ON DELETE SET NULL;
