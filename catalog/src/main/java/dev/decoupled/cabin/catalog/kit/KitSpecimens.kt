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

/**
 * Every specimen, one per catalog row that is built on at least one stack.
 * `KitCoverageTest` fails when a built row has none, when a row built on Views
 * has no Views drawing, or when a specimen names a row the catalog doesn't have.
 */
internal object KitSpecimens {
    val all: List<KitSpecimen> by lazy {
        actionSpecimens() +
        inputSpecimens() +
        surfaceSpecimens() +
        feedbackSpecimens() +
        climateSpecimens() +
        mediaSpecimens() +
        navigationSpecimens() +
        commsSpecimens() +
        voiceSpecimens() +
        vehicleSpecimens() +
        energySpecimens() +
        adasSpecimens() +
        launcherSpecimens() +
        settingsSpecimens() +
        userSpecimens() +
        passengerSpecimens() +
        systemChromeSpecimens() +
        clusterSpecimens()
    }

    private val byRow: Map<String, KitSpecimen> by lazy { all.associateBy { it.row } }

    fun forRow(label: String): KitSpecimen? = byRow[label]
}
