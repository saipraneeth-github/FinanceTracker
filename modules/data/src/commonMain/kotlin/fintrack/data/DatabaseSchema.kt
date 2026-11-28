// FinTrack data schema v1 (A5-001). Owner: A5.
// Draft physical schema for SQLCipher (A5-002). Money = integer minor units (paise for INR).
// Timestamps = ISO-8601 UTC strings. IDs = UUID strings. No floating point columns anywhere.
package fintrack.data

object DatabaseSchema {
    const val SCHEMA_VERSION: Int = 1
    const val SETTING_SCHEMA_VERSION = "schema_version"

    val createStatements: List<String> = listOf(
        """CREATE TABLE IF NOT EXISTS schema_meta (
            version INTEGER NOT NULL CHECK (version >= 1),
            applied_at TEXT NOT NULL
        )""".trimIndent(),

        """CREATE TABLE IF NOT EXISTS settings (
            key TEXT PRIMARY KEY NOT NULL,
            value_json TEXT NOT NULL,
            updated_at TEXT NOT NULL
        )""".trimIndent(),

        """CREATE TABLE IF NOT EXISTS accounts (
            id TEXT PRIMARY KEY NOT NULL,
            name TEXT NOT NULL,
            type TEXT NOT NULL CHECK (type IN ('bank','card','wallet','cash')),
            institution TEXT NOT NULL,
            last4 TEXT CHECK (last4 IS NULL OR last4 GLOB '[0-9][0-9][0-9][0-9]'),
            currency TEXT NOT NULL DEFAULT 'INR' CHECK (length(currency) = 3),
            opening_balance_minor INTEGER NOT NULL DEFAULT 0,
            archived INTEGER NOT NULL DEFAULT 0 CHECK (archived IN (0,1)),
            opening_balance_set_at TEXT,
            updated_at TEXT NOT NULL
        )""".trimIndent(),

        """CREATE TABLE IF NOT EXISTS source_messages (
            id TEXT PRIMARY KEY NOT NULL,
            sender TEXT NOT NULL,
            received_at TEXT NOT NULL,
            body_redacted TEXT NOT NULL,
            body_encrypted TEXT,
            hash TEXT NOT NULL UNIQUE,
            processed_at TEXT,
            extra_json TEXT NOT NULL DEFAULT '{}'
        )""".trimIndent(),

        """CREATE TABLE IF NOT EXISTS merchants (
            id TEXT PRIMARY KEY NOT NULL,
            canonical_name TEXT NOT NULL,
            aliases_json TEXT NOT NULL DEFAULT '[]',
            default_category_id TEXT REFERENCES categories(id) ON UPDATE CASCADE ON DELETE SET NULL,
            updated_at TEXT NOT NULL
        )""".trimIndent(),

        """CREATE TABLE IF NOT EXISTS categories (
            id TEXT PRIMARY KEY NOT NULL,
            name TEXT NOT NULL,
            parent_id TEXT REFERENCES categories(id) ON UPDATE CASCADE ON DELETE SET NULL,
            icon TEXT NOT NULL DEFAULT '',
            kind TEXT NOT NULL CHECK (kind IN ('expense','income','transfer')),
            updated_at TEXT NOT NULL
        )""".trimIndent(),

        """CREATE TABLE IF NOT EXISTS rules (
            id TEXT PRIMARY KEY NOT NULL,
            matchers_json TEXT NOT NULL,
            action_json TEXT NOT NULL,
            priority INTEGER NOT NULL DEFAULT 0,
            created_from TEXT NOT NULL CHECK (created_from IN ('user','auto')),
            enabled INTEGER NOT NULL DEFAULT 1 CHECK (enabled IN (0,1)),
            created_at TEXT NOT NULL,
            updated_at TEXT NOT NULL
        )""".trimIndent(),

        """CREATE TABLE IF NOT EXISTS import_batches (
            id TEXT PRIMARY KEY NOT NULL,
            source TEXT NOT NULL,
            profile_id TEXT,
            created_at TEXT NOT NULL,
            counts_json TEXT NOT NULL DEFAULT '{}',
            undone_at TEXT,
            extra_json TEXT NOT NULL DEFAULT '{}'
        )""".trimIndent(),

        """CREATE TABLE IF NOT EXISTS transactions (
            id TEXT PRIMARY KEY NOT NULL,
            account_id TEXT NOT NULL REFERENCES accounts(id) ON UPDATE CASCADE ON DELETE RESTRICT,
            direction TEXT NOT NULL CHECK (direction IN ('debit','credit')),
            amount_minor INTEGER NOT NULL CHECK (amount_minor >= 0),
            currency TEXT NOT NULL DEFAULT 'INR' CHECK (length(currency) = 3),
            occurred_at TEXT NOT NULL,
            occurred_tz TEXT NOT NULL DEFAULT 'Asia/Kolkata',
            merchant_id TEXT REFERENCES merchants(id) ON UPDATE CASCADE ON DELETE SET NULL,
            raw_merchant TEXT,
            category_id TEXT REFERENCES categories(id) ON UPDATE CASCADE ON DELETE SET NULL,
            note TEXT,
            balance_after_minor INTEGER,
            ref_id TEXT,
            status TEXT NOT NULL DEFAULT 'confirmed' CHECK (status IN ('confirmed','pending_review','ignored')),
            source TEXT NOT NULL CHECK (source IN ('sms','notification','manual','import')),
            source_message_id TEXT REFERENCES source_messages(id) ON UPDATE CASCADE ON DELETE SET NULL,
            template_id TEXT,
            import_batch_id TEXT REFERENCES import_batches(id) ON UPDATE CASCADE ON DELETE SET NULL,
            confidence_parse REAL CHECK (confidence_parse IS NULL OR (confidence_parse >= 0.0 AND confidence_parse <= 1.0)),
            confidence_category REAL CHECK (confidence_category IS NULL OR (confidence_category >= 0.0 AND confidence_category <= 1.0)),
            explanation TEXT NOT NULL DEFAULT '',
            linked_tx_id TEXT REFERENCES transactions(id) ON UPDATE CASCADE ON DELETE SET NULL,
            is_transfer INTEGER NOT NULL DEFAULT 0 CHECK (is_transfer IN (0,1)),
            tags_json TEXT NOT NULL DEFAULT '[]',
            created_at TEXT NOT NULL,
            updated_at TEXT NOT NULL,
            extra_json TEXT NOT NULL DEFAULT '{}'
        )""".trimIndent(),

        """CREATE TABLE IF NOT EXISTS budgets (
            id TEXT PRIMARY KEY NOT NULL,
            category_id TEXT NOT NULL REFERENCES categories(id) ON UPDATE CASCADE ON DELETE CASCADE,
            period TEXT NOT NULL CHECK (period GLOB '[0-9][0-9][0-9][0-9]-[0-1][0-9]'),
            amount_minor INTEGER NOT NULL CHECK (amount_minor >= 0),
            rollover INTEGER NOT NULL DEFAULT 0 CHECK (rollover IN (0,1)),
            updated_at TEXT NOT NULL,
            UNIQUE (category_id, period)
        )""".trimIndent(),

        """CREATE TABLE IF NOT EXISTS goals (
            id TEXT PRIMARY KEY NOT NULL,
            name TEXT NOT NULL,
            target_minor INTEGER NOT NULL CHECK (target_minor >= 0),
            saved_minor INTEGER NOT NULL DEFAULT 0 CHECK (saved_minor >= 0),
            deadline TEXT,
            linked_account_id TEXT REFERENCES accounts(id) ON UPDATE CASCADE ON DELETE SET NULL,
            updated_at TEXT NOT NULL
        )""".trimIndent(),

        """CREATE TABLE IF NOT EXISTS review_items (
            id TEXT PRIMARY KEY NOT NULL,
            tx_id TEXT REFERENCES transactions(id) ON UPDATE CASCADE ON DELETE CASCADE,
            message_id TEXT REFERENCES source_messages(id) ON UPDATE CASCADE ON DELETE CASCADE,
            reason_code TEXT NOT NULL CHECK (reason_code IN (
                'UNPARSED_FINANCIAL','UNKNOWN_SENDER','LOW_PARSE_CONFIDENCE','UNKNOWN_MERCHANT',
                'LOW_CATEGORY_CONFIDENCE','POSSIBLE_DUPLICATE','POSSIBLE_TRANSFER',
                'AMBIGUOUS_ACCOUNT','ANOMALY'
            )),
            suggested_fix TEXT,
            created_at TEXT NOT NULL,
            resolved_at TEXT,
            resolution_json TEXT,
            resolution_type TEXT,
            extra_json TEXT NOT NULL DEFAULT '{}',
            CHECK (tx_id IS NOT NULL OR message_id IS NOT NULL)
        )""".trimIndent(),

        """CREATE TABLE IF NOT EXISTS template_packs (
            id TEXT PRIMARY KEY NOT NULL,
            version INTEGER NOT NULL CHECK (version >= 1),
            country TEXT NOT NULL,
            institution TEXT NOT NULL,
            status TEXT NOT NULL DEFAULT 'needs-real-sample' CHECK (status IN ('needs-real-sample','synthetic-example','verified','deprecated')),
            pack_json TEXT NOT NULL,
            updated_at TEXT NOT NULL
        )""".trimIndent(),
    )

    val indexStatements: List<String> = listOf(
        "CREATE INDEX IF NOT EXISTS idx_accounts_archived ON accounts(archived)",
        "CREATE INDEX IF NOT EXISTS idx_transactions_account_time ON transactions(account_id, occurred_at DESC)",
        "CREATE INDEX IF NOT EXISTS idx_transactions_time ON transactions(occurred_at DESC)",
        "CREATE INDEX IF NOT EXISTS idx_transactions_category_time ON transactions(category_id, occurred_at DESC)",
        "CREATE INDEX IF NOT EXISTS idx_transactions_ref ON transactions(ref_id) WHERE ref_id IS NOT NULL",
        "CREATE INDEX IF NOT EXISTS idx_transactions_status ON transactions(status)",
        "CREATE INDEX IF NOT EXISTS idx_transactions_import_batch ON transactions(import_batch_id) WHERE import_batch_id IS NOT NULL",
        "CREATE INDEX IF NOT EXISTS idx_review_open ON review_items(resolved_at) WHERE resolved_at IS NULL",
        "CREATE INDEX IF NOT EXISTS idx_review_reason ON review_items(reason_code, resolved_at)",
        "CREATE INDEX IF NOT EXISTS idx_budgets_period ON budgets(period)",
        "CREATE INDEX IF NOT EXISTS idx_source_messages_received ON source_messages(received_at DESC)",
        "CREATE INDEX IF NOT EXISTS idx_rules_priority ON rules(enabled, priority DESC)",
    )

    /** Tables in dependency order for creation. Drops, when ever needed, run in reverse. */
    val creationOrder: List<String> = listOf(
        "schema_meta", "settings", "categories", "accounts", "source_messages", "merchants",
        "rules", "import_batches", "transactions", "budgets", "goals", "review_items", "template_packs",
    )
}
