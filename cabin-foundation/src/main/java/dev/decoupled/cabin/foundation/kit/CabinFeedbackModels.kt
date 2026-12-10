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

package dev.decoupled.cabin.foundation.kit

// Shared meaning for the feedback kits on both stacks: the Compose and Views
// toast, banner, status pill and state message take these values.

/**
 * Meaning of a toast, banner, status pill or state message. Success, Warning
 * and Error use the locked safety colors; the brand primary never carries
 * severity.
 */
enum class CabinSeverity {
    /** Neutral information; raised surface and on-surface content. */
    Info,

    /** Completed or healthy; uses the charging (positive) safety role. */
    Success,

    /** Needs attention soon. */
    Warning,

    /** A fault to act on. Announced assertively. */
    Error,
}

/** What a state message explains; each kind has a default icon on each stack. */
enum class CabinStateKind {
    /** Nothing to show yet. */
    Empty,

    /** Something failed; the icon uses the error safety color. */
    Error,

    /** No connection. */
    Offline,

    /** No signed-in profile. */
    SignedOut,

    /** A plan or trial has ended. */
    PlanExpired,

    /** A permission has not been granted. */
    NoPermission,

    /** Not available in the current drive state. */
    Restricted,
}
