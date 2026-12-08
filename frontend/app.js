const API_BASE_URL = "http://localhost:8080";
let currentFilter = "ALL";
let cachedItems = [];

document.addEventListener("DOMContentLoaded", () => {
    setupFormSubmit();
    setupAIMatchButton();
    loadItems();
});

// Switch between Lost Date (LostItem) and Storage Location (FoundItem)
function handleTypeSwitch(type) {
    const lostGroup = document.getElementById("lostDateGroup");
    const storageGroup = document.getElementById("storageLocationGroup");
    if (type === "LOST") {
        lostGroup.style.display = "block";
        storageGroup.style.display = "none";
    } else {
        lostGroup.style.display = "none";
        storageGroup.style.display = "block";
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

    items.forEach(item => {
        const isLost = item.type === "LOST";
        const isResolved = Boolean(item.isResolved);
        const cardStatus = isResolved ? "RESOLVED" : (isLost ? "LOST" : "FOUND");
        const badgeClass = isResolved ? "status-resolved" : (isLost ? "status-lost" : "status-found");
        const imgUrl = `/images/${encodeURIComponent(item.imgPath || "placeholder.jpg")}`;

        const fallbackSvg = `data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='400' height='220' viewBox='0 0 400 220'><rect width='400' height='220' fill='%23eef2ff'/><text x='50%' y='46%' dominant-baseline='middle' text-anchor='middle' font-family='sans-serif' font-size='16' font-weight='bold' fill='%234338ca'>${encodeURIComponent(item.name)}</text><text x='50%' y='60%' dominant-baseline='middle' text-anchor='middle' font-family='monospace' font-size='12' fill='%236366f1'>images/${encodeURIComponent(item.imgPath || "none")}</text></svg>`;

        const extraMetaLine = isLost
            ? `<li><strong>Location:</strong> ${escapeHtml(item.location)}</li>
               <li><strong>Lost Date:</strong> ${escapeHtml(item.lostDate || "N/A")}</li>`
            : `<li><strong>Found At:</strong> ${escapeHtml(item.location)}</li>
               <li><strong>Storage:</strong> ${escapeHtml(item.storageLocation || "N/A")}</li>`;

        const actionButton = isResolved
            ? `<button type="button" class="btn btn-resolved-disabled" disabled>Claimed &amp; Resolved</button>`
            : `<button type="button" class="btn btn-resolve" onclick="markAsResolved('${escapeHtml(item.id)}')">Mark as Resolved</button>`;

        const card = document.createElement("article");
        card.className = `item-card ${isResolved ? "is-resolved" : ""}`;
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
                    <li><strong>Contact:</strong> ${escapeHtml(item.contact)}</li>
                </ul>
            </div>
            <div class="card-footer">
                ${actionButton}
            </div>
        `;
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
        await loadItems();
    } catch (error) {
        showErrorBanner("Error:", error.message);
    }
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
function setFilterTab(btn, status) {
    currentFilter = status;
    document.querySelectorAll(".filter-tab").forEach(tab => tab.classList.remove("active"));
    btn.classList.add("active");
    filterCardsUI();
}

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
function toggleDemoError() {
    const banner = document.getElementById("errorBanner");
    document.getElementById("errorTitle").textContent = "InvalidItemException:";
    document.getElementById("errorMessage").textContent = "Item name and description cannot be empty. Please complete all required fields.";
    banner.style.display = banner.style.display === "none" ? "flex" : "none";
}

function showErrorBanner(title, message) {
    const banner = document.getElementById("errorBanner");
    document.getElementById("errorTitle").textContent = title;
    document.getElementById("errorMessage").textContent = message;
    banner.style.display = "flex";
}

function hideErrorBanner() {
    document.getElementById("errorBanner").style.display = "none";
}

function toggleDemoAI() {
    const panel = document.getElementById("aiResultPanel");
    panel.style.display = panel.style.display === "none" ? "block" : "none";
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