/*
 * Copyright (C) 2026 The Cabin Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.decoupled.cabin.catalog.kit

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every built catalog row is drawn, on exactly the stacks the catalog says it
 * is built on. A component can't be added to the kit without a specimen (and
 * so a golden), and a specimen can't claim a stack the code doesn't have.
 */
class KitCoverageTest {
    private val rows = KitManifest.rows.associateBy { it.label }

    @Test
    fun everyBuiltRowHasASpecimenOnEachBuiltStack() {
        val problems = KitManifest.rows.mapNotNull { row ->
            val specimen = KitSpecimens.forRow(row.label)
            val wantCompose = row.compose == KitStatus.Kit
            val wantViews = row.views == KitStatus.Kit
            when {
                specimen == null && (wantCompose || wantViews) -> "${row.label}: built, no specimen"
                specimen == null -> null
                (specimen.compose != null) != wantCompose -> "${row.label}: Compose drawing ${specimen.compose != null}, catalog says ${row.compose}"
                (specimen.views != null) != wantViews -> "${row.label}: Views drawing ${specimen.views != null}, catalog says ${row.views}"
                else -> null
            }
        }
        assertTrue("Kit specimens out of step with the catalog:\n  " + problems.joinToString("\n  "), problems.isEmpty())
    }

    @Test
    fun everySpecimenNamesOneCatalogRow() {
        val unknown = KitSpecimens.all.map { it.row }.filter { it !in rows }
        val doubled = KitSpecimens.all.groupBy { it.row }.filterValues { it.size > 1 }.keys
        assertTrue("Specimens for rows the catalog doesn't have: $unknown", unknown.isEmpty())
        assertTrue("Rows with more than one specimen: $doubled", doubled.isEmpty())
    }
}
