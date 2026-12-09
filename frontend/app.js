const API_BASE_URL = "http://localhost:8080";
let currentFilter = "ALL";
let cachedItems = [];

document.addEventListener("DOMContentLoaded", () => {
    setupFormSubmit();
    setupAIMatchButton();
    setupUnresolveButtons();
    buildIconTrack();
    loadItems();
    realignFilterIndicator();
});

// Clone the header icon set until the track is comfortably wider than the
// visible strip, so the -50% CSS loop always has icons ahead of the edge
// and never jumps back mid-scroll (the old "gif reset" bug)
function buildIconTrack() {
    const track = document.getElementById("iconTrack");
    const strip = document.querySelector(".header-icons");
    const set = track ? track.querySelector(".icon-set") : null;
    if (!track || !strip || !set) return;

    // Always at least one duplicate (2 sets) so the loop math holds
    let sets = [...track.querySelectorAll(".icon-set")];
    while (sets.length < 2 || track.scrollWidth < strip.clientWidth * 2) {
        track.appendChild(set.cloneNode(true));
        sets = [...track.querySelectorAll(".icon-set")];
        if (sets.length > 12) break; // safety valve for very wide screens
    }
}

// Delegated clicks for the hover-swap "Mark as Unresolved" buttons
// (cards re-render constantly, so binding lives on the grid container)
function setupUnresolveButtons() {
    const grid = document.getElementById("itemsGrid");
    if (!grid) return;
    grid.addEventListener("click", (e) => {
        const btn = e.target.closest(".btn-unresolve");
        if (btn) unmarkAsResolved(btn.dataset.id);
    });
}

// Switch between Lost Date (LostItem) and Storage Location (FoundItem)
// Also slides the toggle's selection indicator between the two options
function handleTypeSwitch(type) {
    const lostGroup = document.getElementById("lostDateGroup");
    const storageGroup = document.getElementById("storageLocationGroup");
    const toggle = document.getElementById("typeToggle");
    if (type === "LOST") {
        lostGroup.style.display = "block";
        storageGroup.style.display = "none";
        if (toggle) toggle.classList.remove("is-found");
    } else {
        lostGroup.style.display = "none";
        storageGroup.style.display = "block";
        if (toggle) toggle.classList.add("is-found");
    }
}

// Fetch all items from Java backend (GET /items)
async function loadItems() {
    hideErrorBanner();
    try {
        const response = await fetch(`${API_BASE_URL}/items`);
        if (!response.ok) {
            throw new Error(`HTTP ${response.status}`);
        }
        cachedItems = await response.json();
        renderItemCards(cachedItems);
        populateAILostDropdown(cachedItems);
        filterCardsUI();
    } catch (error) {
        showErrorBanner("ConnectionError", "Cannot reach Java backend at localhost:8080. Make sure MainApp is running.");
    }
}

// Inline SVG icons for item card meta rows (location, date, storage, contact)
const META_ICONS = {    location: '<svg class="meta-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/></svg>',
    date: '<svg class="meta-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>',
    storage: '<svg class="meta-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M21 8v13H3V8"/><path d="M1 3h22v5H1z"/><path d="M10 12h4"/></svg>',
    contact: '<svg class="meta-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72c.12.9.34 1.78.66 2.62a2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.46-1.23a2 2 0 0 1 2.11-.45c.84.32 1.72.54 2.62.66A2 2 0 0 1 22 16.92z"/></svg>'
};

// Soft pastel tints for item cards; color is stable per item ID (hash-based,
// so re-rendering or filtering never shuffles a card's color)
const CARD_TINTS = ["tint-purple", "tint-green", "tint-pink", "tint-blue"];

function getCardTint(itemId) {
    let hash = 0;
    for (let i = 0; i < itemId.length; i++) {
        hash = (hash * 31 + itemId.charCodeAt(i)) >>> 0;
    }
    return CARD_TINTS[hash % CARD_TINTS.length];
}

// Render cards into #itemsGrid using Member 3's exact CSS classes
function renderItemCards(items) {
    const grid = document.getElementById("itemsGrid");
    if (!grid) return;
    grid.innerHTML = "";

    if (!items || items.length === 0) {
        grid.innerHTML = `<p style="color: #64748b; padding: 12px;">No records found in items.txt yet.</p>`;
        document.getElementById("visibleItemCount").textContent = "0";
        return;
    }

    items.forEach((item, index) => {
        const isLost = item.type === "LOST";
        const isResolved = Boolean(item.isResolved);
        const cardStatus = isResolved ? "RESOLVED" : (isLost ? "LOST" : "FOUND");
        const badgeClass = isResolved ? "status-resolved" : (isLost ? "status-lost" : "status-found");
        const imgUrl = `/images/${encodeURIComponent(item.imgPath || "placeholder.jpg")}`;

        const fallbackSvg = `data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='400' height='220' viewBox='0 0 400 220'><rect width='400' height='220' fill='%23f4f4f5'/><text x='50%' y='46%' dominant-baseline='middle' text-anchor='middle' font-family='sans-serif' font-size='16' font-weight='bold' fill='%230a0a0a'>${encodeURIComponent(item.name)}</text><text x='50%' y='60%' dominant-baseline='middle' text-anchor='middle' font-family='monospace' font-size='12' fill='%2371717a'>images/${encodeURIComponent(item.imgPath || "none")}</text></svg>`;

        const extraMetaLine = isLost
            ? `<li>${META_ICONS.location}<span><strong>Location:</strong> ${escapeHtml(item.location)}</span></li>
               <li>${META_ICONS.date}<span><strong>Lost Date:</strong> ${escapeHtml(item.lostDate || "N/A")}</span></li>`
            : `<li>${META_ICONS.location}<span><strong>Found At:</strong> ${escapeHtml(item.location)}</span></li>
               <li>${META_ICONS.storage}<span><strong>Storage:</strong> ${escapeHtml(item.storageLocation || "N/A")}</span></li>`;

        const actionButton = isResolved
            ? `<button type="button" class="btn-unresolve" data-id="${escapeHtml(item.id)}">
                   <span class="label-resolved">Claimed &amp; Resolved</span>
                   <span class="label-unresolve">Mark as Unresolved</span>
               </button>`
            : `<button type="button" class="btn btn-resolve" onclick="markAsResolved('${escapeHtml(item.id)}')">Mark as Resolved</button>`;

        const card = document.createElement("article");
        card.className = `item-card ${getCardTint(item.id)} ${isResolved ? "is-resolved" : ""}`;
        card.setAttribute("data-status", cardStatus);
        card.setAttribute("data-search", `${item.id} ${item.name} ${item.description} ${item.location}`.toLowerCase());

        card.innerHTML = `
            <div class="card-media">
                <img src="${imgUrl}" alt="${escapeHtml(item.name)}" onerror="this.onerror=null; this.src='${fallbackSvg}';" />
                <span class="status-badge ${badgeClass}">${cardStatus}</span>
                <span class="item-id-tag">#${escapeHtml(item.id)}</span>
            </div>
            <div class="card-body">
                <div class="item-category">${isLost ? "Lost Item Report" : "Found Item Report"}</div>
                <h3 class="item-title">${escapeHtml(item.name)}</h3>
                <p class="item-desc">${escapeHtml(item.description)}</p>
                <ul class="item-meta">
                    ${extraMetaLine}
                    <li>${META_ICONS.contact}<span><strong>Contact:</strong> ${escapeHtml(item.contact)}</span></li>
                </ul>
            </div>
            <div class="card-footer">
                ${actionButton}
            </div>
        `;
        // Stagger the entrance so cards cascade in instead of popping at once
        card.style.animationDelay = `${Math.min(index * 0.05, 0.5)}s`;
        grid.appendChild(card);
    });
}

// Populate the Gemini AI dropdown with unresolved LOST items
function populateAILostDropdown(items) {
    const select = document.getElementById("aiLostItemSelect");
    if (!select) return;

    const lostItems = items.filter(i => i.type === "LOST" && !i.isResolved);
    if (lostItems.length === 0) {
        select.innerHTML = `<option value="">No active LOST items available</option>`;
        return;
    }

    select.innerHTML = lostItems
        .map(item => `<option value="${escapeHtml(item.id)}">[${escapeHtml(item.id)}] ${escapeHtml(item.name)} (${escapeHtml(item.location)})</option>`)
        .join("");
}

// Handle Form Submission -> POST /add
function setupFormSubmit() {
    const form = document.getElementById("reportForm");
    if (!form) return;

    form.addEventListener("submit", async (e) => {
        e.preventDefault();
        hideErrorBanner();

        const submitBtn = document.getElementById("submitItemBtn");
        submitBtn.disabled = true;
        submitBtn.textContent = "Submitting...";

        try {
            const type = document.querySelector('input[name="itemType"]:checked').value;
            const name = document.getElementById("itemName").value;
            const category = document.getElementById("itemCategory").value;
            const rawDesc = document.getElementById("itemDescription").value;
            const location = document.getElementById("campusLocation").value;
            const contact = document.getElementById("contactInfo").value;
            const extraField = type === "LOST"
                ? document.getElementById("lostDate").value
                : document.getElementById("storageLocation").value;

            // Prefix category into description if description is provided (keeps 9-column items.txt intact)
            const description = rawDesc.trim() ? `[${category}] ${rawDesc.trim()}` : "";

            // Read uploaded image as Base64 if selected
            let imageName = "";
            let imageBase64 = "";
            const fileInput = document.getElementById("itemImageFile");
            if (fileInput && fileInput.files.length > 0) {
                const file = fileInput.files[0];
                imageName = file.name;
                imageBase64 = await readFileAsBase64(file);
            }

            const payload = {
                type,
                name,
                description,
                location,
                contact,
                extraField,
                imageName,
                imageBase64
            };

            const response = await fetch(`${API_BASE_URL}/add`, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(payload)
            });

            const data = await response.json();
            if (!response.ok) {
                throw new Error(data.error || "Failed to add item.");
            }

            form.reset();
            handleTypeSwitch("LOST");
            await loadItems();
        } catch (error) {
            showErrorBanner("Custom Exception Caught:", error.message);
        } finally {
            submitBtn.disabled = false;
            submitBtn.textContent = "Submit Report";
        }
    });
}

// Mark item as resolved -> POST /resolve
async function markAsResolved(itemId) {
    hideErrorBanner();

    const confirmed = window.confirm(`Mark item ${itemId} as resolved?\n\nThis marks the report as claimed/resolved and cannot be undone from the UI.`);
    if (!confirmed) return;

    try {
        const response = await fetch(`${API_BASE_URL}/resolve`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ id: itemId })
        });

        const data = await response.json();
        if (!response.ok) {
            throw new Error(data.error || "Failed to resolve item.");
        }
        celebrateCard(itemId);
        await loadItems();
    } catch (error) {
        showErrorBanner("Error:", error.message);
    }
}

// Revert a resolved item back to active -> POST /unresolve
async function unmarkAsResolved(itemId) {
    hideErrorBanner();

    const confirmed = window.confirm(`Mark item ${itemId} as unresolved?\n\nThe report will return to its active unresolved state.`);
    if (!confirmed) return;

    try {
        const response = await fetch(`${API_BASE_URL}/unresolve`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ id: itemId })
        });

        const data = await response.json();
        if (!response.ok) {
            throw new Error(data.error || "Failed to unresolve item.");
        }
        await loadItems();
    } catch (error) {
        showErrorBanner("Error:", error.message);
    }
}

// Burst confetti inside the resolved item's card before the grid re-renders
const CONFETTI_COLORS = ["#7c6cd9", "#6abf8e", "#d985b3", "#85a8dd", "#f2c94c", "#ffffff"];

function celebrateCard(itemId) {
    const target = [...document.querySelectorAll("#itemsGrid .item-card")].find(el => el.textContent.includes(`#${itemId}`));
    if (!target) return;

    // Anchor a fixed overlay to the card's on-screen rect (on document.body)
    // so the grid re-render after /resolve never destroys the burst mid-flight
    const rect = target.getBoundingClientRect();
    const layer = document.createElement("div");
    layer.className = "confetti-layer";
    layer.style.left = `${rect.left}px`;
    layer.style.top = `${rect.top}px`;
    layer.style.width = `${rect.width}px`;
    layer.style.height = `${rect.height}px`;
    document.body.appendChild(layer);
    const pieceCount = 26;

    for (let i = 0; i < pieceCount; i++) {
        const piece = document.createElement("div");
        piece.className = "confetti-piece";
        piece.style.left = `${Math.random() * 100}%`;
        piece.style.top = `${Math.random() * 30}%`;
        piece.style.backgroundColor = CONFETTI_COLORS[Math.floor(Math.random() * CONFETTI_COLORS.length)];

        // Random horizontal drift, fall distance, spin, and timing per piece
        piece.style.setProperty("--confetti-x", `${(Math.random() - 0.5) * 120}px`);
        piece.style.setProperty("--confetti-y", `${rect.height * 0.6 + Math.random() * 60}px`);
        piece.style.setProperty("--confetti-rot", `${(Math.random() > 0.5 ? 1 : -1) * (180 + Math.random() * 360)}deg`);
        piece.style.animationDelay = `${Math.random() * 0.15}s`;
        piece.style.animationDuration = `${0.8 + Math.random() * 0.6}s`;
        layer.appendChild(piece);
    }

    // Remove the layer once every piece has finished falling
    setTimeout(() => layer.remove(), 1800);
}

// Run Gemini AI Smart Match -> POST /ai-match
function setupAIMatchButton() {
    const btn = document.getElementById("runAiMatchBtn");
    if (!btn) return;

    btn.addEventListener("click", async () => {
        hideErrorBanner();
        const select = document.getElementById("aiLostItemSelect");
        const resultBody = document.getElementById("aiResultBody");
        const selectedId = select ? select.value : "";

        if (!selectedId) {
            showErrorBanner("InvalidItemException:", "Please select a LOST item first before running AI Match.");
            return;
        }

        btn.disabled = true;
        btn.textContent = "Matching...";
        resultBody.innerHTML = `
            <div class="ai-match-badge">Querying Gemini API...</div>
            <p class="ai-explanation">Comparing <strong>${escapeHtml(selectedId)}</strong> against all unresolved Found items in Java backend...</p>
        `;

        try {
            const response = await fetch(`${API_BASE_URL}/ai-match`, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ id: selectedId })
            });

            const data = await response.json();
            if (!response.ok) {
                throw new Error(data.error || "AI Service error.");
            }

            resultBody.innerHTML = `
                <div class="ai-match-badge">Gemini AI Analysis Complete</div>
                <div class="ai-pickup-box">
                    <span class="ai-pickup-label">AI Match Result for ${escapeHtml(selectedId)}:</span>
                    <p class="ai-explanation" style="margin-top: 4px; white-space: pre-line;">${escapeHtml(data.matchResult)}</p>
                </div>
            `;
        } catch (error) {
            resultBody.innerHTML = `
                <div class="ai-match-badge" style="background:#fee2e2; color:#b91c1c;">AI Service Unavailable</div>
                <p class="ai-explanation">${escapeHtml(error.message)}</p>
            `;
            showErrorBanner("AIServiceException:", error.message);
        } finally {
            btn.disabled = false;
            btn.textContent = "Find Match";
        }
    });
}

// Filter & Search Tabs
// Slides the black indicator pill behind whichever tab the user clicks
function setFilterTab(btn, status) {
    currentFilter = status;
    document.querySelectorAll(".filter-tab").forEach(tab => tab.classList.remove("active"));
    btn.classList.add("active");
    moveFilterIndicator(btn);
    filterCardsUI();
}

// Position the sliding indicator under a tab based on its measured size
function moveFilterIndicator(btn) {
    const indicator = document.getElementById("filterIndicator");
    if (!indicator || !btn) return;
    indicator.style.width = `${btn.offsetWidth}px`;
    indicator.style.left = `${btn.offsetLeft}px`;
}

// Re-align the indicator with the active tab after cards re-render / resize
function realignFilterIndicator() {
    const active = document.querySelector(".filter-tab.active");
    if (active) moveFilterIndicator(active);
}

window.addEventListener("resize", realignFilterIndicator);

function filterCardsUI() {
    const query = document.getElementById("searchInput").value.trim().toLowerCase();
    const cards = document.querySelectorAll("#itemsGrid .item-card");
    let visible = 0;

    cards.forEach(card => {
        const status = card.getAttribute("data-status");
        const text = (card.getAttribute("data-search") + " " + card.innerText).toLowerCase();
        const matchesStatus = currentFilter === "ALL" || status === currentFilter;
        const matchesQuery = !query || text.includes(query);

        if (matchesStatus && matchesQuery) {
            card.style.display = "flex";
            visible++;
        } else {
            card.style.display = "none";
        }
    });

    document.getElementById("visibleItemCount").textContent = visible;
}

// UI Demo Preview & Error Helpers
function showErrorBanner(title, message) {
    const banner = document.getElementById("errorBanner");
    document.getElementById("errorTitle").textContent = title;
    document.getElementById("errorMessage").textContent = message;
    banner.style.display = "flex";
    banner.scrollIntoView({ behavior: "smooth", block: "center" });
}

function hideErrorBanner() {
    document.getElementById("errorBanner").style.display = "none";
}

function readFileAsBase64(file) {
    return new Promise((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(reader.result);
        reader.onerror = reject;
        reader.readAsDataURL(file);
    });
}

function escapeHtml(str) {
    if (str === null || str === undefined) return "";
    return String(str)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;");
}