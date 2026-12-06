const API_BASE_URL = "http://localhost:8080";

document.addEventListener("DOMContentLoaded", () => {
    setupTypeToggle();
    setupFormSubmit();
    setupAIMatchButton();
    loadItems();
});

function setupTypeToggle() {
    const typeSelect = document.getElementById("itemType");
    const lostDateGroup = document.getElementById("lostDateGroup");
    const storageGroup = document.getElementById("storageLocationGroup");
    if (!typeSelect) return;

    const updateVisibility = () => {
        if (typeSelect.value === "LOST") {
            if (lostDateGroup) lostDateGroup.style.display = "block";
            if (storageGroup) storageGroup.style.display = "none";
        } else {
            if (lostDateGroup) lostDateGroup.style.display = "none";
            if (storageGroup) storageGroup.style.display = "block";
        }
    };
    typeSelect.addEventListener("change", updateVisibility);
    updateVisibility();
}

async function loadItems() {
    hideErrorBanner();
    try {
        const response = await fetch(`${API_BASE_URL}/items`);
        if (!response.ok) {
            throw new Error((await response.text()) || `HTTP ${response.status}`);
        }
        const items = await response.json();
        renderItemCards(items);
    } catch (error) {
        showErrorBanner("Failed to load items: " + error.message);
    }
}

function renderItemCards(items) {
    const grid = document.getElementById("itemsGrid");
    if (!grid) return;

    grid.innerHTML = "";
    if (!items || items.length === 0) {
        grid.innerHTML = `<p class="empty-msg">No lost or found items recorded yet.</p>`;
        return;
    }

    items.forEach(item => {
        const isLost = item.type === "LOST" || (item.id && item.id.startsWith("L"));
        const badgeText = isLost ? "LOST" : "FOUND";
        const badgeClass = isLost ? "badge-lost" : "badge-found";
        const statusText = item.isResolved ? "Resolved" : "Active";
        const extraDetail = isLost
            ? `<p><strong>Lost Date:</strong> ${item.lostDate || "N/A"}</p>`
            : `<p><strong>Storage Spot:</strong> ${item.storageLocation || "N/A"}</p>`;
        const imgSrc = item.imgPath ? `../images/${item.imgPath}` : "../images/placeholder.jpg";

        const card = document.createElement("div");
        card.className = `item-card ${item.isResolved ? "resolved-card" : ""}`;
        card.innerHTML = `
            <div class="card-header">
                <span class="badge ${badgeClass}">${badgeText}</span>
                <span class="item-id">#${item.id}</span>
                <span class="status-tag">${statusText}</span>
            </div>
            <img src="${imgSrc}" alt="${item.name}" class="item-photo" onerror="this.src='../images/placeholder.jpg'"/>
            <div class="card-body">
                <h3>${item.name}</h3>
                <p><strong>Description:</strong> ${item.description}</p>
                <p><strong>Location:</strong> ${item.location}</p>
                ${extraDetail}
                <p><strong>Contact:</strong> ${item.contact}</p>
            </div>
            <div class="card-actions">
                ${!item.isResolved ? `<button class="btn-resolve" onclick="markAsResolved('${item.id}')">Mark as Resolved</button>` : ""}
            </div>
        `;
        grid.appendChild(card);
    });
}

function setupFormSubmit() {
    const form = document.getElementById("reportForm");
    if (!form) return;

    form.addEventListener("submit", async (e) => {
        e.preventDefault();
        hideErrorBanner();

        const formData = new FormData();
        formData.append("type", document.getElementById("itemType").value);
        formData.append("id", document.getElementById("itemId").value.trim());
        formData.append("name", document.getElementById("itemName").value.trim());
        formData.append("description", document.getElementById("itemDescription").value.trim());
        formData.append("location", document.getElementById("itemLocation").value.trim());
        formData.append("contact", document.getElementById("itemContact").value.trim());
        formData.append("lostDate", document.getElementById("lostDate")?.value.trim() || "");
        formData.append("storageLocation", document.getElementById("storageLocation")?.value.trim() || "");

        const imageInput = document.getElementById("itemImage");
        if (imageInput && imageInput.files.length > 0) {
            formData.append("image", imageInput.files[0]);
            formData.append("imgPath", imageInput.files[0].name);
        } else {
            formData.append("imgPath", "");
        }

        try {
            const response = await fetch(`${API_BASE_URL}/add`, {
                method: "POST",
                body: formData
            });

            if (response.status !== 200) {
                throw new Error((await response.text()) || "Validation error from Java backend.");
            }

            form.reset();
            setupTypeToggle();
            await loadItems();
        } catch (error) {
            showErrorBanner(error.message);
        }
    });
}

async function markAsResolved(itemId) {
    hideErrorBanner();
    try {
        const response = await fetch(`${API_BASE_URL}/resolve`, {
            method: "POST",
            headers: { "Content-Type": "text/plain" },
            body: itemId
        });

        if (response.status !== 200) {
            throw new Error((await response.text()) || "Failed to update item status.");
        }
        await loadItems();
    } catch (error) {
        showErrorBanner(error.message);
    }
}

function setupAIMatchButton() {
    const aiBtn = document.getElementById("aiMatchBtn");
    if (!aiBtn) return;

    aiBtn.addEventListener("click", async () => {
        hideErrorBanner();
        const spinner = document.getElementById("aiSpinner");
        const resultBox = document.getElementById("aiResultBox");
        const queryDesc = document.getElementById("aiQueryInput")?.value.trim() || "";

        if (spinner) spinner.style.display = "block";
        if (resultBox) resultBox.innerHTML = "";

        try {
            const response = await fetch(`${API_BASE_URL}/ai-match`, {
                method: "POST",
                headers: { "Content-Type": "text/plain" },
                body: queryDesc
            });

            if (response.status !== 200) {
                throw new Error((await response.text()) || "AI matching service failed.");
            }

            const matchResult = await response.text();
            if (resultBox) {
                resultBox.innerHTML = `<div class="ai-success"><h4>AI Match Suggestions:</h4><p>${matchResult}</p></div>`;
            }
        } catch (error) {
            showErrorBanner("AI Service Error: " + error.message);
        } finally {
            if (spinner) spinner.style.display = "none";
        }
    });
}

function showErrorBanner(message) {
    const banner = document.getElementById("errorAlertBanner");
    if (banner) {
        banner.textContent = "Error: " + message;
        banner.style.display = "block";
    } else {
        alert("Error: " + message);
    }
}

function hideErrorBanner() {
    const banner = document.getElementById("errorAlertBanner");
    if (banner) {
        banner.style.display = "none";
        banner.textContent = "";
    }
}
