(function (window, document) {
  var STORAGE_KEY = "shoppro_guest_cart_v1";

  function parseNumber(value, fallback) {
    var num = Number(value);
    return Number.isFinite(num) ? num : fallback;
  }

  function normalizeQty(value) {
    var qty = parseNumber(value, 1);
    return qty > 0 ? Math.floor(qty) : 1;
  }

  function getGuestCart() {
    try {
      var raw = window.localStorage.getItem(STORAGE_KEY);
      if (!raw) {
        return [];
      }
      var parsed = JSON.parse(raw);
      if (!Array.isArray(parsed)) {
        return [];
      }
      return parsed
        .map(function (item) {
          return {
            productId: parseNumber(item.productId, 0),
            quantity: normalizeQty(item.quantity),
          };
        })
        .filter(function (item) {
          return item.productId > 0;
        });
    } catch (err) {
      return [];
    }
  }

  function saveGuestCart(items) {
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(items));
  }

  function clearGuestCart() {
    window.localStorage.removeItem(STORAGE_KEY);
  }

  function formatMoney(value) {
    var amount = parseNumber(value, 0);
    return amount.toLocaleString("vi-VN") + " đ";
  }

  function addGuestItem(productId, quantity) {
    var items = getGuestCart();
    var found = items.find(function (item) {
      return item.productId === productId;
    });
    if (found) {
      found.quantity += quantity;
    } else {
      items.push({ productId: productId, quantity: quantity });
    }
    saveGuestCart(items);
  }

  async function callApi(url, method, body) {
    var response = await fetch(url, {
      method: method,
      headers: {
        "Content-Type": "application/json",
      },
      credentials: "same-origin",
      body: body ? JSON.stringify(body) : undefined,
    });

    if (!response.ok) {
      throw new Error("Request failed: " + response.status);
    }

    return response.json();
  }

  function flashButton(button, text) {
    if (!button) {
      return;
    }
    var previous = button.innerHTML;
    button.disabled = true;
    button.innerHTML = text;
    window.setTimeout(function () {
      button.disabled = false;
      button.innerHTML = previous;
    }, 900);
  }

  function readProductId(form) {
    var input = form.querySelector('input[name="productId"]');
    return parseNumber(input && input.value, 0);
  }

  function readQuantity(form) {
    var input = form.querySelector('input[name="quantity"]');
    return normalizeQty(input && input.value);
  }

  function bindAddForms(config) {
    var forms = document.querySelectorAll("form[data-cart-add]");
    forms.forEach(function (form) {
      form.addEventListener("submit", async function (event) {
        var productId = readProductId(form);
        var quantity = readQuantity(form);
        if (productId <= 0) {
          return;
        }

        var submitButton = form.querySelector('button[type="submit"]');
        event.preventDefault();

        if (config.loggedIn) {
          try {
            await callApi("/api/cart/items", "POST", {
              productId: productId,
              quantity: quantity,
            });
            flashButton(submitButton, '<i class="fas fa-check"></i>');
          } catch (err) {
            window.alert("Khong the them vao gio hang. Vui long thu lai.");
          }
          return;
        }

        addGuestItem(productId, quantity);
        flashButton(submitButton, '<i class="fas fa-check"></i>');
      });
    });
  }

  function bindCartForms(config) {
    if (!config.loggedIn) {
      return;
    }

    var updateForms = document.querySelectorAll("form[data-cart-update]");
    updateForms.forEach(function (form) {
      form.addEventListener("submit", async function (event) {
        event.preventDefault();
        var productId = readProductId(form);
        if (productId <= 0) {
          return;
        }
        var quantity = readQuantity(form);
        try {
          await callApi("/api/cart/items/" + productId, "PUT", {
            quantity: quantity,
          });
          window.location.reload();
        } catch (err) {
          window.alert("Khong the cap nhat so luong. Vui long thu lai.");
        }
      });
    });

    var removeForms = document.querySelectorAll("form[data-cart-remove]");
    removeForms.forEach(function (form) {
      form.addEventListener("submit", async function (event) {
        event.preventDefault();
        var productId = readProductId(form);
        if (productId <= 0) {
          return;
        }
        try {
          await callApi("/api/cart/items/" + productId, "DELETE");
          window.location.reload();
        } catch (err) {
          window.alert("Khong the xoa san pham. Vui long thu lai.");
        }
      });
    });
  }

  async function syncGuestCartIfNeeded(config) {
    if (!config.loggedIn) {
      return;
    }

    var params = new URLSearchParams(window.location.search);
    var shouldSync = params.get("justLoggedIn") === "1" || config.autoSync;
    if (!shouldSync) {
      return;
    }

    var guestItems = getGuestCart();
    if (guestItems.length === 0) {
      if (params.has("justLoggedIn")) {
        params.delete("justLoggedIn");
        var url =
          window.location.pathname +
          (params.toString() ? "?" + params.toString() : "");
        window.history.replaceState({}, "", url);
      }
      return;
    }

    try {
      await callApi("/api/cart/sync", "POST", { items: guestItems });
      clearGuestCart();
      params.delete("justLoggedIn");
      var cleanUrl =
        window.location.pathname +
        (params.toString() ? "?" + params.toString() : "");
      window.history.replaceState({}, "", cleanUrl);
      return true;
    } catch (err) {
      // Keep local storage data to retry sync on next login.
      return false;
    }

    return false;
  }

  function getGuestCartMap() {
    var map = new Map();
    getGuestCart().forEach(function (item) {
      map.set(item.productId, item.quantity);
    });
    return map;
  }

  function updateGuestItemQuantity(productId, quantity) {
    var items = getGuestCart();
    var updated = [];
    items.forEach(function (item) {
      if (item.productId !== productId) {
        updated.push(item);
        return;
      }
      if (quantity > 0) {
        updated.push({
          productId: productId,
          quantity: normalizeQty(quantity),
        });
      }
    });
    saveGuestCart(updated);
  }

  function removeGuestItem(productId) {
    var items = getGuestCart().filter(function (item) {
      return item.productId !== productId;
    });
    saveGuestCart(items);
  }

  async function fetchGuestProducts(guestItems) {
    if (!guestItems.length) {
      return [];
    }
    var ids = guestItems
      .map(function (item) {
        return item.productId;
      })
      .join(",");
    var response = await fetch(
      "/api/products/cart-preview?ids=" + encodeURIComponent(ids),
      {
        credentials: "same-origin",
      },
    );
    if (!response.ok) {
      throw new Error("Load products failed");
    }
    return response.json();
  }

  function buildGuestRow(product, quantity) {
    var safeName = product.name || "San pham";
    var safeImage =
      product.image && String(product.image).trim() !== ""
        ? product.image
        : "https://via.placeholder.com/120x120?text=ShopPro";
    var unitPrice = parseNumber(product.price, 0);
    var lineTotal = unitPrice * quantity;
    return (
      '<tr data-guest-product-id="' +
      product.id +
      '">' +
      '<td><div class="d-flex align-items-center gap-2">' +
      '<img class="cart-item-thumb" src="' +
      safeImage +
      '" alt="thumb" />' +
      '<a href="/shop/products/' +
      product.id +
      '" style="text-decoration: none; color: #1f2a37">' +
      safeName +
      "</a>" +
      "</div></td>" +
      "<td>" +
      formatMoney(unitPrice) +
      "</td>" +
      '<td><form class="d-flex gap-2" data-guest-cart-update="true">' +
      '<input type="hidden" name="productId" value="' +
      product.id +
      '" />' +
      '<input class="form-control form-control-sm" type="number" min="1" name="quantity" value="' +
      quantity +
      '" />' +
      '<button class="btn btn-sm btn-outline-primary" type="submit">Update</button>' +
      "</form></td>" +
      "<td>" +
      formatMoney(lineTotal) +
      "</td>" +
      '<td class="text-center"><form data-guest-cart-remove="true">' +
      '<input type="hidden" name="productId" value="' +
      product.id +
      '" />' +
      '<button class="btn btn-sm btn-outline-danger" type="submit"><i class="fas fa-trash"></i></button>' +
      "</form></td>" +
      "</tr>"
    );
  }

  function bindGuestCartRowEvents(renderAgain) {
    var updateForms = document.querySelectorAll("form[data-guest-cart-update]");
    updateForms.forEach(function (form) {
      form.addEventListener("submit", function (event) {
        event.preventDefault();
        var productId = readProductId(form);
        var quantity = readQuantity(form);
        updateGuestItemQuantity(productId, quantity);
        renderAgain();
      });
    });

    var removeForms = document.querySelectorAll("form[data-guest-cart-remove]");
    removeForms.forEach(function (form) {
      form.addEventListener("submit", function (event) {
        event.preventDefault();
        var productId = readProductId(form);
        removeGuestItem(productId);
        renderAgain();
      });
    });
  }

  async function renderGuestCartPage(config) {
    if (config.loggedIn) {
      return;
    }

    var guestRoot = document.querySelector("[data-guest-cart-root]");
    if (!guestRoot) {
      return;
    }

    var tbody = document.getElementById("guest-cart-body");
    var totalNode = document.getElementById("guest-cart-total");
    var emptyAlert = document.getElementById("server-empty-cart-alert");
    if (!tbody || !totalNode) {
      return;
    }

    var guestItems = getGuestCart();
    if (!guestItems.length) {
      guestRoot.style.display = "none";
      if (emptyAlert) {
        emptyAlert.style.display = "block";
      }
      return;
    }

    try {
      var products = await fetchGuestProducts(guestItems);
      var quantityMap = getGuestCartMap();
      var rows = [];
      var total = 0;

      products.forEach(function (product) {
        var quantity = quantityMap.get(product.id) || 1;
        total += parseNumber(product.price, 0) * quantity;
        rows.push(buildGuestRow(product, quantity));
      });

      tbody.innerHTML = rows.join("");
      totalNode.textContent = formatMoney(total);
      guestRoot.style.display = "block";
      if (emptyAlert) {
        emptyAlert.style.display = "none";
      }

      bindGuestCartRowEvents(function () {
        renderGuestCartPage(config);
      });
    } catch (err) {
      if (emptyAlert) {
        emptyAlert.textContent = "Khong the tai gio hang. Vui long thu lai.";
      }
    }
  }

  window.HybridCart = {
    init: async function (config) {
      var safeConfig = {
        loggedIn: !!(config && config.loggedIn),
        autoSync: !!(config && config.autoSync),
        reloadOnSync: !!(config && config.reloadOnSync),
      };
      var synced = await syncGuestCartIfNeeded(safeConfig);
      if (synced && safeConfig.reloadOnSync) {
        window.location.reload();
        return;
      }
      bindAddForms(safeConfig);
      bindCartForms(safeConfig);
      await renderGuestCartPage(safeConfig);
    },
    getGuestCart: getGuestCart,
    clearGuestCart: clearGuestCart,
  };
})(window, document);
