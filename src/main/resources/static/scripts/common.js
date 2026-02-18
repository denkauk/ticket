function fixSeq() {
    $('.station_seq').each((i, elem_) => {
        let elem = $(elem_);
        let fix = (attr) => {
            let attrVal = elem.attr(attr);
            if (!attrVal) return;
            elem.attr(attr, i);
        };
        fix('value');
    });
}

function sortableTable(form) {
    let table = form.find('table');
    let sort = table.data('sort');

    table.find('thead [data-sort]').each((idx, elem) => {
        $(elem)
            .addClass('pe-auto')
            .dblclick((e) => {
                let heading = $(e.delegateTarget);
                let hSort = heading.data('sort');
                let hSortDirection = heading.data('sort-direction');

                if (hSort === sort) {
                    hSortDirection = table.data('sort-direction') === 'ASC' ? 'DESC' : 'ASC';
                }
                form.find('input[name=sort]').val(hSort + ',' + hSortDirection);
                form.submit();
            });
    });
}

function fixedTwoDecimals(elem){
    let val = $(elem).val();

    if (val){
        $(elem).val(parseFloat(val).toFixed(2));
    }
}

function allowComma(elem) {
    let $elem = $(elem);

    $elem.on('keydown', function (e) {
        if (e.keyCode == 188) {
            e.preventDefault();
            e.target.setAttribute("type","text");
            e.target.value = e.target.value + ".00";
            e.target.setSelectionRange(e.target.value.length - 2, e.target.value.length);
            e.target.setAttribute("type","number");
        }
    });
}

function allowComma2(elem) {
    elem.on('keydown', function (e) {
        if (e.keyCode == 188) {
            e.preventDefault();
            e.target.setAttribute("type","text");
            e.target.value = e.target.value + ".00";
            e.target.setSelectionRange(e.target.value.length - 2, e.target.value.length);
            e.target.setAttribute("type","number");
        }
    });
}

$(document).ready(function () {
    $('input[type="number"].fixedTwoDecimals').each(function (index){
      fixedTwoDecimals(this);
    })

    $(document).on('change', 'input[type="number"].fixedTwoDecimals', function (){
        fixedTwoDecimals(this);
    })

    $('form').submit(function () {
        fixSeq();
    });
})

$(document).on('show.td', function() {
    $('.date-container-days').children('.dow').each(function () {
        var element = $(this);
        element.text(element.text().substring(0, 4));
    });
});