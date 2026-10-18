/*
 * Omnix Gallery Search & Client-side Filter
 */
function filterGallery() {
    const input = document.getElementById('gallerySearch');
    if (!input) return;
    const query = input.value.toLowerCase().trim();
    const cards = document.querySelectorAll('.gallery-card');
    let visibleCount = 0;

    cards.forEach(card => {
        const text = (card.getAttribute('data-search') || '').toLowerCase();
        if (!query || text.includes(query)) {
            card.style.display = '';
            visibleCount++;
        } else {
            card.style.display = 'none';
        }
    });

    const counter = document.getElementById('searchCount');
    if (counter) {
        counter.textContent = query ? `${visibleCount} of ${cards.length} items` : `${cards.length} items`;
    }
}

// Backward compatibility alias
function filterItems() {
    filterGallery();
}
