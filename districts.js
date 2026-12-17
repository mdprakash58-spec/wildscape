let parks = {
    "Hassan": [
        {
            name: "Bisle Reserve Forest",
            place: "Sakleshpur, Hassan",
            category: "Forest",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Bisle-ReserverForest.jpg"
        },
        {
            name: "Manjarabad Fort",
            place: "Sakleshpur, Hassan",
            category: "Historical Place",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Manjarabad%20fort.jpg"
        }
    ],
    "Mysuru": [
        {
            name: "Nagarahole National Park",
            place: "Mysuru region",
            category: "National Park",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Nagarhole%20National%20Park%2C%20Karnataka.jpg"
        },
        {
            name: "Karanji Lake Nature Park",
            place: "Mysuru",
            category: "Nature Park",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Karanji%20Lake%2C%20Mysore%28Karnataka%29.jpg"
        }
    ],
    "Kodagu": [
        {
            name: "Pushpagiri Wildlife Sanctuary",
            place: "Kodagu",
            category: "Wildlife Santuary",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Pushpagiri%20WildlifeSanctuary-Coorg.jpg"
        },
        {
            name: "Brahmagiri Wildlife Sanctuary",
            place: "Kodagu",
            category: "Wildlife sanctuary",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Brahmagiri%20wildlife%20sanctuary.jpg"
        }
    ],

   "Chikkamagaluru": [
        {
            name: "Kudremukh National Park",
            place: "Chikkamagaluru",
            category: "National park",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Kudremukha%20National%20Park.jpg"
        },
        {
            name: "Bhadra Wildlife Sanctuary",
            place: "Chikkamagaluru region",
            category: "wildlife Sanctury",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Bhadra%20rainforest%20dk.JPG"
        }
    ],

    "Uttara Kannada": [
        {
            name: "Dandeli Wildlife Sanctuary",
            place: "Dandeli, Uttara Kannada",
            category: "wildlife Sanctuary",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Nature%20of%20dandeli.jpg"
        },
        {
            name: "Anshi National Park",
            place: "Uttara Kannada",
            category: "National Park",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Kali%20river%20habitat%20shot.jpg"
        }
    ],

    "Shivamogga": [
        {
            name: "Sharavathi Valley Wildlife Sanctuary",
            place: "Shivamogga",
            category: "Wildlife Santuary",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Sharavathi%20Valley.jpg"
        },
        {
            name: "Shettihalli Wildlife Sanctuary",
            place: "Shivamogga",
            category: "Wildlife Sanctuary",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Shettihalli%204.jpg"
        }
    ],
    "Dakshina Kannada": [
        {
            name: "Kudremukh National Park",
            place: "Dakshina Kannada region",
            category: "National Park",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Kudremukha%20forest.jpg"
        },
        {
            name: "Western Ghats Forest",
            place: "Western Ghats, Karnataka",
            category: "Forest",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Forests%20of%20the%20Western%20Ghat.jpg"
        }
    ],

    "Belagavi": [
        {
            name: "Bhimgad Wildlife Sanctuary",
            place: "Belagavi",
            category: "Wildlife Santuary",
            image: "https://www.optfind.com/Tourism/ImageTesting/Bhimgad-Wildlife-Sanctuary-Belagavi-Karnataka-India-293-1200x1200.jpg"
        },
        {
            name: "Chorla Ghat",
            place: "Belagavi",
            category: "Nature Spot",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Chorla-Ghat-Sep-2020.jpg"
        }
    ],
    "Bengaluru": [
        {
            name: "Bannerghatta National Park",
            place: "Bengaluru",
            category: "National Park",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Bannerghatta%20Park%20Banner.jpg"
        },
        {
            name: "Turahalli Forest",
            place: "Bengaluru",
            category: "Forest",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Turahalli%20Forest%2C%20Bangalore%20%282024%29%2001.jpg"
            }
    ],
    "Chamarajanagar": [
        {
            name: "Bandipur National Park",
            place: "Chamarajanagar",
            category: "National Park",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/Bandipur%20National%20Park%2C%20Karnataka%2C%20Nature.jpg"
        },
        {
            name: "BRT Tiger Reserve",
            place: "Chamarajanagar",
            category: "Wildlife Sanctuary",
            image: "https://commons.wikimedia.org/wiki/Special:FilePath/BRT%20Tiger%20Reserve%20entrance%20Hondarabalu.jpg"
        }
    ]
};

window.addEventListener("DOMContentLoaded", async function() {
    try {
        const records = await wildScapeRequest("/api/parks");
        if (!records.length) return;
        const grouped = {};
        records.forEach(park => {
            grouped[park.district] ||= [];
            grouped[park.district].push({ id: park.id, name: park.name, place: park.place, category: park.category, image: park.image });
        });
        parks = grouped;
    } catch (error) {
        console.error("Could not load parks from WildScape:", error);
    }
});

function showParks(district) {
    const section = document.getElementById("parksSection");
    const selectedParks = parks[district];

    if (!selectedParks) {
        section.innerHTML = "<h2>Park information not available</h2>";
        return;
    }

    section.innerHTML = `
        <h2>${district} - Explore Nature</h2>

        <div class="park-list">
            ${selectedParks.map((park, index) => `
                <div class="park-card">

                    <img
                        src="${park.image}"
                        alt="${park.name}"
                        loading="lazy"
                        onerror="
                            this.style.display='none';
                            this.nextElementSibling.style.display='flex';
                        "
                    >

                    <div class="no-photo" style="display:none">
                        Photo unavailable
                    </div>

                    <h3>${park.name}</h3>
                    <p>📍 ${park.place}</p>

                    <button onclick="showDetails('${district}', ${index})">
                        EXPLORE PARK
                    </button>
                    <button onclick="addToFavorites('${district}', ${index})">
    ❤️ ADD TO FAVORITES
</button>

                </div>
            `).join("")}
        </div>
    `;

    section.scrollIntoView({ behavior: "smooth" });
}

async function showDetails(district, index) {
    let park = Object.assign({ district: district }, parks[district][index]);
    try {
        park = await wildScapeRequest("/api/parks/lookup?district=" + encodeURIComponent(district) + "&name=" + encodeURIComponent(park.name));
    } catch (error) {
        console.error("Using local park details:", error);
    }
    localStorage.setItem("selectedPark", JSON.stringify(park));
    window.location.href = "park-details.html";
}
async function showFavorites() {
    const section = document.getElementById("parksSection");
    try {
        const favorites = await wildScapeRequest("/api/favorites");
        if (favorites.length === 0) {
            section.innerHTML = '<h2 style="color:#C5A66A;text-align:center;">No Favorite Parks Yet</h2>';
            return;
        }
        section.innerHTML = `
            <h2 style="color:#C5A66A;text-align:center;">MY FAVORITE PARKS</h2>
            <div class="park-list">
                ${favorites.map(park => `
                    <div class="park-card">
                        <img src="${escapeHtml(park.image)}" alt="${escapeHtml(park.name)}">
                        <h3>${escapeHtml(park.name)}</h3><p>${escapeHtml(park.place)}</p>
                        <button onclick="removeFavorite(${park.id})">REMOVE</button>
                    </div>`).join("")}
            </div>`;
    } catch (error) {
        alert(error.status === 401 ? "Please log in to view your saved favorites." : error.message);
        if (error.status === 401) window.location.href = "login.html?next=districts.html";
    }
}

async function removeFavorite(parkId) {
    try {
        await wildScapeRequest("/api/favorites/" + parkId, { method: "DELETE" });
        await showFavorites();
    } catch (error) { alert(error.message); }
}

async function addToFavorites(district, index) {
    const park = parks[district][index];
    try {
        const record = await wildScapeRequest("/api/parks/lookup?district=" + encodeURIComponent(district) + "&name=" + encodeURIComponent(park.name));
        await wildScapeRequest("/api/favorites/" + record.id, { method: "POST" });
        alert("Park added to Favorites!");
    } catch (error) {
        alert(error.status === 401 ? "Please log in to save favorites to your account." : error.message);
        if (error.status === 401) window.location.href = "login.html?next=districts.html";
    }
}
