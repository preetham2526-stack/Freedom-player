
  
  let selectionMode = false;
  let pressTimer;
  let justLongPressed = false;
  
  const folders = document.querySelectorAll('.folder-item');
  const ribbon = document.getElementById('bottomRibbon');
  const fab = document.getElementById('fabPlay');
  
  function toggleSelectionMode(state) {
    selectionMode = state;
    if (state) {
      ribbon.classList.add('active');
      fab.style.transform = 'scale(0)'; // hide FAB when ribbon is up
    } else {
      ribbon.classList.remove('active');
      fab.style.transform = 'scale(1)';
      folders.forEach(f => f.classList.remove('selected'));
      document.querySelectorAll('.video-item').forEach(v => v.classList.remove('selected'));
    }
  }

  folders.forEach(folder => {
    folder.addEventListener('mousedown', () => {
      pressTimer = setTimeout(() => {
        justLongPressed = true;
        toggleSelectionMode(true);
        folder.classList.add('selected');
      }, 500); // 500ms long press
    });
    folder.addEventListener('touchstart', () => {
      pressTimer = setTimeout(() => {
        justLongPressed = true;
        toggleSelectionMode(true);
        folder.classList.add('selected');
      }, 500);
    }, {passive: true});
    
    const cancelPress = () => clearTimeout(pressTimer);
    folder.addEventListener('mouseup', cancelPress);
    folder.addEventListener('mouseleave', cancelPress);
    folder.addEventListener('touchend', cancelPress);
    folder.addEventListener('touchcancel', cancelPress);
    
    
    // Normal click logic
    folder.addEventListener('click', (e) => {
      if (justLongPressed) {
        justLongPressed = false;
        e.preventDefault(); e.stopPropagation();
        return;
      }
      if (selectionMode) {
        e.preventDefault();
        e.stopPropagation();
        folder.classList.toggle('selected');
        // If no folders selected, exit selection mode
        if (!document.querySelector('.folder-item.selected')) {
          toggleSelectionMode(false);
        }
      } else {
        // Normal click opens video grid
        document.getElementById('viewFolders').style.display = 'none';
        document.getElementById('viewVideos').style.display = 'block';
        document.getElementById('btnBackToFolders').style.display = 'flex';
        document.getElementById('appBarTitle').innerText = folder.querySelector('.folder-name').innerText;
      }
    });
  });

  // Modal Logic
  const overlay = document.getElementById('modalOverlay');
  const cards = document.querySelectorAll('.modal-card');
  
  function openModal(id) {
    cards.forEach(c => c.classList.remove('active'));
    const target = document.getElementById(id);
    if(target) {
      target.classList.add('active');
      overlay.classList.add('open');
    }
  }
  window.closeModal = () => { overlay.classList.remove('open'); };

  document.querySelectorAll('.radio-item').forEach(item => {
    item.addEventListener('click', (e) => {
      // Find siblings and remove selected
      const siblings = e.currentTarget.parentElement.querySelectorAll('.radio-item');
      siblings.forEach(s => s.classList.remove('selected'));
      e.currentTarget.classList.add('selected');
    });
  });

  
  document.getElementById('btnMarkAs').addEventListener('click', () => openModal('modalMarkAs'));
  document.getElementById('btnRename').addEventListener('click', () => openModal('modalRename'));
  document.getElementById('btnDelete').addEventListener('click', () => openModal('modalDelete'));
  document.getElementById('btnProperties').addEventListener('click', () => openModal('modalProperties'));

  // Select All logic

  // Video 3-dot menu logic (Single-File Action)
  
  
  
  // Bulletproof Event Delegation for Video 3-Dot Menus
  document.addEventListener('click', (e) => {
    const btn = e.target.closest('.video-menu-btn');
    if (btn) {
      e.stopPropagation();
      e.preventDefault();
      
      const videoItem = btn.closest('.video-item');
      if (!videoItem) return;
      
      if (typeof selectionMode !== 'undefined' && selectionMode) {
        videoItem.classList.toggle('selected');
        return;
      }
      
      document.querySelectorAll('.folder-item.selected, .video-item.selected').forEach(el => el.classList.remove('selected'));
      videoItem.classList.add('selected');
      
      const ribbon = document.getElementById('bottomRibbon');
      if (ribbon) ribbon.classList.add('active');
      
      const fab = document.getElementById('fabPlay');
      if (fab) fab.style.transform = 'scale(0)';
    }
  }, true); // Use capture phase to guarantee it fires before anything else!

  // Extend selection logic to video items so we can select/deselect them
  document.querySelectorAll('.video-item').forEach(video => {
    // Override the inline onclick="window.location.href='mockup.html'"
    video.removeAttribute('onclick');
    
    video.addEventListener('click', (e) => {
      if (justLongPressed) {
        justLongPressed = false;
        e.preventDefault(); e.stopPropagation();
        return;
      }
      if (selectionMode) {
        e.preventDefault(); e.stopPropagation();
        video.classList.toggle('selected');
        // If nothing selected (folders or videos), close ribbon
        if (!document.querySelector('.folder-item.selected') && !document.querySelector('.video-item.selected')) {
          toggleSelectionMode(false);
        }
      } else {
        // If single action menu is open, we can close it, but since we navigate away it doesn't really matter
        window.location.href = 'mockup.html';
      }
    });
  });
  
  // Fix Select All to include videos and force selection mode
  document.getElementById('btnSelectAll').addEventListener('click', () => {
    // If we were in single-file mode, clicking Select All escalates us to multi-select mode
    selectionMode = true; 
    
    if (document.getElementById('viewVideos').style.display === 'block') {
      document.querySelectorAll('.video-item').forEach(v => v.classList.add('selected'));
    } else {
      document.querySelectorAll('.folder-item').forEach(f => f.classList.add('selected'));
    }
  });

  
  // Share logic
  document.getElementById('btnShare').addEventListener('click', () => {
    if (navigator.share) {
      navigator.share({
        title: 'Freedom Player',
        text: 'Sharing these files from Freedom Player...',
      }).catch(console.error);
    } else {
      alert("Opening System Share Dialog...");
    }
  });

  document.getElementById('btnCopyTo').addEventListener('click', () => openModal('modalCopyTo'));
  document.getElementById('btnCutTo').addEventListener('click', () => openModal('modalCopyTo'));
  
  // Close menus/selection if clicking empty space in ANY content view
  document.querySelectorAll('.content').forEach(contentDiv => {
    contentDiv.addEventListener('click', (e) => {
      if (!e.target.closest('.folder-item') && !e.target.closest('.video-item')) {
        toggleSelectionMode(false); // Close multi-select
        closeSingleActionMenu(); // Close single-file menu
      }
    });
  });
  
  function closeSingleActionMenu() {
    // Unselect anything that was single-selected
    if (!selectionMode) {
      document.querySelectorAll('.folder-item.selected, .video-item.selected').forEach(el => el.classList.remove('selected'));
      document.getElementById('bottomRibbon').classList.remove('active');
      document.getElementById('fabPlay').style.transform = 'scale(1)';
    }
  }


  
  // Drawer Logic
  const btnHamburger = document.getElementById('btnHamburger');
  const drawer = document.getElementById('sideDrawer');
  const drawerOverlay = document.getElementById('drawerOverlay');
  
  btnHamburger?.addEventListener('click', () => {
    drawer.classList.add('open');
    drawerOverlay.classList.add('open');
  });
  drawerOverlay?.addEventListener('click', () => {
    drawer.classList.remove('open');
    drawerOverlay.classList.remove('open');
  });

  // Dropdown Logic
  const btnThreeDot = document.getElementById('btnThreeDot');
  const threeDotMenu = document.getElementById('threeDotMenu');
  
  btnThreeDot?.addEventListener('click', (e) => {
    e.stopPropagation();
    threeDotMenu.classList.toggle('open');
  });
  
  // Close dropdown when clicking anywhere else
  document.addEventListener('click', (e) => {
    if (threeDotMenu && !threeDotMenu.contains(e.target) && e.target !== btnThreeDot) {
      threeDotMenu.classList.remove('open');
    }
  });

  // View Mode Logic
  document.getElementById('btnViewMode')?.addEventListener('click', () => {
    threeDotMenu.classList.remove('open');
    openModal('modalViewMode');
  });

  // Link to Video Player
  const openPlayer = () => { window.location.href = 'mockup.html'; };
  
  document.getElementById('fabPlay').addEventListener('click', openPlayer);

  // Folders to Videos View logic
  const viewFolders = document.getElementById('viewFolders');
  const viewVideos = document.getElementById('viewVideos');
  const btnBackToFolders = document.getElementById('btnBackToFolders');
  const appBarTitle = document.getElementById('appBarTitle');
  

  
  // Back button logic
  btnBackToFolders?.addEventListener('click', () => {
    viewVideos.style.display = 'none';
    viewFolders.style.display = 'grid';
    btnBackToFolders.style.display = 'none';
    appBarTitle.innerText = 'Folders';
  });


  // Search Logic
  const searchOverlay = document.getElementById('searchOverlay');
  const btnSearchOpen = document.getElementById('btnSearchOpen');
  const btnCloseSearch = document.getElementById('btnCloseSearch');
  const btnClearSearch = document.getElementById('btnClearSearch');
  const searchInput = document.getElementById('searchInput');

  btnSearchOpen?.addEventListener('click', () => {
    searchOverlay.style.display = 'flex';
    searchInput.focus();
  });

  const clearAndCloseSearch = () => {
    searchOverlay.style.display = 'none';
    searchInput.value = '';
    searchInput.dispatchEvent(new Event('input')); // trigger reset
  };
  btnCloseSearch?.addEventListener('click', clearAndCloseSearch);
  
  btnClearSearch?.addEventListener('click', () => {
    searchInput.value = '';
    searchInput.focus();
    searchInput.dispatchEvent(new Event('input'));
  });

  searchInput?.addEventListener('input', (e) => {
    const q = e.target.value.toLowerCase();
    btnClearSearch.style.display = q.length > 0 ? 'block' : 'none';
    
    // Check which view is currently active
    if (document.getElementById('viewFolders').style.display !== 'none') {
      document.querySelectorAll('.folder-item').forEach(f => {
        const text = f.querySelector('.folder-name').innerText.toLowerCase();
        f.style.display = text.includes(q) ? 'flex' : 'none';
      });
    } else {
      document.querySelectorAll('.video-item').forEach(v => {
        const text = v.querySelector('.video-title').innerText.toLowerCase();
        v.style.display = text.includes(q) ? 'flex' : 'none';
      });
    }
  });

  // Quick Setting Modal
  document.getElementById('btnQuickSetting')?.addEventListener('click', () => {
    openModal('modalQuickSetting');
  });
  
  // Toggle segmented controls visually
  document.querySelectorAll('.segment').forEach(seg => {
    seg.addEventListener('click', (e) => {
      const siblings = e.currentTarget.parentElement.querySelectorAll('.segment');
      siblings.forEach(s => s.classList.remove('active'));
      e.currentTarget.classList.add('active');
    });
  });
  
  // Toggle sort icons visually
  document.querySelectorAll('.sort-icon').forEach(icon => {
    icon.addEventListener('click', (e) => {
      const siblings = e.currentTarget.closest('.sort-icons').querySelectorAll('.sort-icon');
      siblings.forEach(s => s.classList.remove('active'));
      e.currentTarget.classList.add('active');
    });
  });


  // Add Folder / Show Hidden logic
  document.getElementById('btnAddFolder')?.addEventListener('click', () => {
    openModal('modalCreateFolder');
  });
  
  let showHidden = false;
  document.getElementById('btnShowHidden')?.addEventListener('click', (e) => {
    showHidden = !showHidden;
    const hiddenFiles = document.querySelectorAll('.hidden-file');
    hiddenFiles.forEach(f => f.style.display = showHidden ? 'flex' : 'none');
    e.currentTarget.style.fill = showHidden ? '#88A9C3' : '#aaa';
  });
