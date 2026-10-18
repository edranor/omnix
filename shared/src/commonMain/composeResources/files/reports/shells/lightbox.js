/*
 * Omnix Image Lightbox Modal
 */
function openModal(card) {
    const modal = document.getElementById('imageModal');
    const modalImg = document.getElementById('modalImg');
    const modalTitle = document.getElementById('modalTitle');
    const modalSubtitle = document.getElementById('modalSubtitle');
    const modalTags = document.getElementById('modalTags');

    if (!modal) return;

    const img = card.querySelector('.card-image');
    const title = card.querySelector('.card-title')?.textContent || '';
    const subtitle = card.querySelector('.card-subtitle')?.textContent || '';
    const tags = Array.from(card.querySelectorAll('.tag-badge')).map(t => t.textContent);

    if (img && img.src) {
        modalImg.src = img.src;
        modalImg.style.display = 'block';
    } else {
        modalImg.style.display = 'none';
    }

    modalTitle.textContent = title;
    modalSubtitle.textContent = subtitle;

    modalTags.innerHTML = '';
    tags.forEach(tag => {
        const span = document.createElement('span');
        span.className = 'tag-badge';
        span.textContent = tag;
        modalTags.appendChild(span);
    });

    modal.classList.add('active');
}

function closeModal(event) {
    const modal = document.getElementById('imageModal');
    if (modal) {
        modal.classList.remove('active');
    }
}

document.addEventListener('keydown', function(e) {
    if (e.key === 'Escape') {
        closeModal();
    }
});
